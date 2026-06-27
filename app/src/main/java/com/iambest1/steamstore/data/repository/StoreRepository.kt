package com.iambest1.steamstore.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.FeaturedGame
import com.iambest1.steamstore.data.api.model.GameInfo
import com.iambest1.steamstore.util.GameIds
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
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

data class CacheWrapper(
    val version: Int = 1,
    val data: StoreHomeData
)

@Singleton
class StoreRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiService: SteamApiService,
    private val gameRepository: GameRepository
) {
    private val _homeData = MutableStateFlow<StoreHomeData?>(null)
    val homeData: StateFlow<StoreHomeData?> = _homeData

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore

    private val _hasMoreYearly = MutableStateFlow(true)
    val hasMoreYearly: StateFlow<Boolean> = _hasMoreYearly

    private val _randomRecommendations = MutableStateFlow<List<GameInfo>>(emptyList())
    val randomRecommendations: StateFlow<List<GameInfo>> = _randomRecommendations

    private val _isLoadingRandom = MutableStateFlow(false)
    val isLoadingRandom: StateFlow<Boolean> = _isLoadingRandom

    private data class PendingSection(val title: String, val appIds: List<Int>)
    private val pendingSections = mutableListOf<PendingSection>()
    private val yearlyLoadedTitles = mutableSetOf<String>()

    private val gameCache = mutableMapOf<Int, GameInfo>()
    private val gson = Gson()
    private val cacheVersion = 3
    private val cacheFile get() = File(context.filesDir, "store_home_cache.json")

    fun getCachedGame(appId: Int): GameInfo? = gameCache[appId]

    fun getSection(index: Int): StoreSection? = _homeData.value?.sections?.getOrNull(index)

    suspend fun refreshStore() {
        try {
            val freshData = fetchFromStorePage() ?: fetchFromApis()
            if (freshData != null) {
                cacheGames(freshData.bannerGames)
                freshData.sections.forEach { cacheGames(it.games) }
                _homeData.value = freshData
                saveToFile(freshData)
                loadYearlyGames()
                refreshRandomRecommendations()
            }
        } catch (_: Exception) { }
    }

    private fun cacheGames(games: List<GameInfo>) {
        games.forEach { gameCache[it.appId] = it }
    }

    suspend fun loadStore() {
        _isLoading.value = true
        _error.value = null

        // 1. Try file cache first (instant)
        val fileCached = loadFromFile()
        if (fileCached != null) {
            cacheGames(fileCached.bannerGames)
            fileCached.sections.forEach { cacheGames(it.games) }
            _homeData.value = fileCached
        }

        // 2. Fetch fresh data from network
        try {
            val freshData = fetchFromStorePage() ?: fetchFromApis()
            if (freshData != null) {
                cacheGames(freshData.bannerGames)
                freshData.sections.forEach { cacheGames(it.games) }
                _homeData.value = freshData
                saveToFile(freshData)
            } else if (_homeData.value == null) {
                _error.value = "无法加载游戏数据，请检查网络后下拉刷新"
            }
        } catch (_: Exception) {
            if (_homeData.value == null) {
                _error.value = "无法加载游戏数据，请检查网络后下拉刷新"
            }
        }
        _isLoading.value = false

        // 3. Load yearly top games in background
        loadYearlyGames()

        // 4. Load random recommendations
        refreshRandomRecommendations()
    }

    private suspend fun loadYearlyGames() {
        val currentData = _homeData.value ?: return
        val existingTitles = currentData.sections.map { it.title }.toSet()
        yearlyLoadedTitles.clear()
        yearlyLoadedTitles.addAll(existingTitles)
        val cal = Calendar.getInstance()
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH) + 1

        // Build queue: monthly + yearly sections not yet loaded
        pendingSections.clear()

        val monthlyYear = if (GameIds.monthlyTopGames.containsKey(currentYear)) currentYear
            else GameIds.monthlyTopGames.keys.maxOrNull() ?: currentYear
        val monthlyData = GameIds.monthlyTopGames[monthlyYear]
        val maxMonth = if (monthlyYear == currentYear) currentMonth else 12

        if (monthlyData != null) {
            for (month in maxMonth downTo 1) {
                val appIds = monthlyData[month] ?: continue
                val title = "${monthlyYear}年${month}月热销"
                if (title in yearlyLoadedTitles) continue
                pendingSections.add(PendingSection(title, appIds))
            }
        }

        val yearStart = monthlyYear - 1
        for (year in yearStart downTo (yearStart - 9)) {
            val appIds = GameIds.yearlyTopGames[year] ?: continue
            val title = "${year} 年度热销"
            if (title in yearlyLoadedTitles) continue
            pendingSections.add(PendingSection(title, appIds))
        }

        // Load first batch immediately
        loadMoreYearlyGames(3)
    }

    suspend fun loadMoreYearlyGames(count: Int = 2) {
        if (pendingSections.isEmpty()) {
            _hasMoreYearly.value = false
            return
        }
        _isLoadingMore.value = true

        val batch = pendingSections.take(count).toList()
        pendingSections.removeAll(batch)

        for (section in batch) {
            loadSection(section.title, section.appIds)
        }

        yearlyLoadedTitles.addAll(batch.map { it.title })
        _isLoadingMore.value = false
        _hasMoreYearly.value = pendingSections.isNotEmpty()
        _homeData.value?.let { saveToFile(it) }
    }

    private suspend fun loadSection(title: String, appIds: List<Int>) {
        try {
            val games = gameRepository.fetchGames(appIds)
            if (games.isNotEmpty()) {
                val updated = _homeData.value ?: return
                _homeData.value = updated.copy(sections = updated.sections + StoreSection(title, games))
                cacheGames(games)
            }
            delay(1500)
        } catch (_: Exception) { }
    }

    suspend fun refreshRandomRecommendations() {
        _isLoadingRandom.value = true
        try {
            // Collect all unique historical top-selling appIds
            val allHistorical = (
                GameIds.yearlyTopGames.values.flatten() +
                GameIds.monthlyTopGames.values.flatMap { it.values }.flatten()
            ).distinct()

            if (allHistorical.isEmpty()) {
                _isLoadingRandom.value = false
                return
            }

            // Pick 10 random
            val picked = allHistorical.shuffled().take(10)

            // Fetch uncached games
            val uncachedIds = picked.filter { it !in gameCache }
            if (uncachedIds.isNotEmpty()) {
                val fetched = gameRepository.fetchGames(uncachedIds)
                cacheGames(fetched)
            }

            // Build final list in picked order
            _randomRecommendations.value = picked.mapNotNull { gameCache[it] }
        } catch (_: Exception) { }
        _isLoadingRandom.value = false
    }

    private suspend fun saveToFile(data: StoreHomeData) = withContext(Dispatchers.IO) {
        try {
            cacheFile.writeText(gson.toJson(CacheWrapper(cacheVersion, data)))
        } catch (_: Exception) { }
    }

    private suspend fun loadFromFile(): StoreHomeData? = withContext(Dispatchers.IO) {
        try {
            if (!cacheFile.exists()) return@withContext null
            val json = cacheFile.readText()
            if (json.isBlank()) return@withContext null
            val wrapper = gson.fromJson(json, CacheWrapper::class.java) ?: return@withContext null
            if (wrapper.version < cacheVersion) { cacheFile.delete(); return@withContext null }
            val data = wrapper.data
            if (data.sections.isEmpty()) null else data
        } catch (_: Exception) { null }
    }

    private fun buildFromHardcoded(games: List<GameInfo>): StoreHomeData {
        val banner = games.filter { it.appId in GameIds.bannerGameIds }
        val grid = games.filter { it.appId in GameIds.gridGameIds }
        return StoreHomeData(
            bannerGames = banner,
            sections = listOf(StoreSection("热销商品", grid))
        )
    }

    private suspend fun fetchFromStorePage(): StoreHomeData? {
        return try {
            val response = apiService.getStoreHomePage()
            val html = response.string()
            parseStoreHtml(html)
        } catch (_: Exception) { null }
    }

    private fun parseStoreHtml(html: String): StoreHomeData? {
        val tabConfigs = listOf(
            "tab_newreleases_content" to (null as Boolean?),
            "tab_topsellers_content" to null,
            "tab_upcoming_content" to true,
            "tab_specials_content" to null
        )

        val sections = mutableListOf<StoreSection>()
        val allGames = mutableListOf<GameInfo>()

        for ((tabId, comingSoonFlag) in tabConfigs) {
            val games = parseTabSection(html, tabId, comingSoonFlag == true)
            val title = when (tabId) {
                "tab_newreleases_content" -> "新品与热门"
                "tab_topsellers_content" -> "热销商品"
                "tab_upcoming_content" -> "即将推出"
                "tab_specials_content" -> "特别优惠"
                else -> continue
            }
            if (games.isNotEmpty()) {
                sections.add(StoreSection(title, games))
                allGames.addAll(games)
            }
        }

        if (sections.isEmpty()) return null

        val bannerGames = allGames.take(5)
        return StoreHomeData(bannerGames = bannerGames, sections = sections)
    }

    private fun parseTabSection(html: String, tabId: String, comingSoon: Boolean = false): List<GameInfo> {
        val sectionStart = html.indexOf("id=\"$tabId\"")
        if (sectionStart == -1) return emptyList()
        val sectionEnd = html.indexOf("</div>", html.indexOf("</div>", sectionStart + 500) + 1)
        val sectionHtml = if (sectionEnd > sectionStart) html.substring(sectionStart, minOf(sectionEnd + 500, html.length)) else html.substring(sectionStart, minOf(sectionStart + 10000, html.length))

        val itemPattern = Regex("""<a[^>]*href="[^"]*app/(\d+)[^"]*"[^>]*class="[^"]*tab_item[^"]*"[^>]*>""")
        val namePattern = Regex("""tab_item_name[^>]*>([^<]+)<""")
        val imgPattern = Regex("""<img[^>]*src="([^"]*capsule[^"]*)"[^>]*>""")
        val discountPctPattern = Regex("""discount_pct[^>]*>([^<]+)<""")
        val originalPricePattern = Regex("""discount_original_price[^>]*>([^<]+)<""")
        val finalPricePattern = Regex("""discount_final_price[^>]*>([^<]+)<""")
        val regularPricePattern = Regex("""<div class="discount_final_price">([^<]+)<""")

        val items = itemPattern.findAll(sectionHtml).toList()
        val games = mutableListOf<GameInfo>()

        for (match in items.take(15)) {
            val appId = match.groupValues[1].toIntOrNull() ?: continue
            val itemStart = match.range.first
            val itemEnd = minOf(itemStart + 1500, sectionHtml.length)
            val itemHtml = sectionHtml.substring(itemStart, itemEnd)

            val name = namePattern.find(itemHtml)?.groupValues?.get(1)?.trim() ?: continue
            val img = imgPattern.find(itemHtml)?.groupValues?.get(1) ?: ""
            val headerImage = img.replace("capsule_184x69", "header").replace("capsule_sm_120", "header")
                .ifEmpty { "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg" }

            val discountPct = discountPctPattern.find(itemHtml)?.groupValues?.get(1)?.trim()?.replace(Regex("[^0-9]"), "")?.toIntOrNull() ?: 0
            val originalPrice = originalPricePattern.find(itemHtml)?.groupValues?.get(1)?.trim() ?: ""
            val finalPriceMatch = finalPricePattern.find(itemHtml)?.groupValues?.get(1)?.trim()
            val regularPriceMatch = regularPricePattern.find(itemHtml)?.groupValues?.get(1)?.trim()
            val finalPrice = finalPriceMatch ?: regularPriceMatch ?: ""
            val isFree = !comingSoon && (finalPrice.contains("免费") || finalPrice.contains("Free"))

            games.add(GameInfo(
                appId = appId,
                name = name,
                shortDescription = "",
                headerImage = headerImage,
                isFree = isFree,
                originalPrice = if (comingSoon) "" else originalPrice,
                finalPrice = when {
                    comingSoon -> "未定价"
                    isFree -> "免费开玩"
                    finalPrice.isNotEmpty() -> finalPrice
                    else -> "未定价"
                },
                discountPercent = if (comingSoon) 0 else discountPct,
                screenshots = emptyList(),
                publishers = emptyList(),
                releaseDate = "",
                comingSoon = comingSoon
            ))
        }
        return games
    }

    private suspend fun fetchFromApis(): StoreHomeData? = coroutineScope {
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
            ?.let { sections.add(StoreSection("特别优惠", it)) }

        categories?.newReleases?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("新品与热门", it)) }

        categories?.topSellers?.items?.mapNotNull { it.toGameInfo() }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("热销商品", it)) }

        categories?.comingSoon?.items?.mapNotNull { it.toGameInfo(comingSoon = true) }
            ?.takeIf { it.isNotEmpty() }
            ?.let { sections.add(StoreSection("即将推出", it)) }

        StoreHomeData(
            bannerGames = bannerGames.ifEmpty { sections.firstOrNull()?.games?.take(3) ?: emptyList() },
            sections = sections
        )
    }
}

private fun FeaturedGame.toGameInfo(comingSoon: Boolean = false): GameInfo? {
    if (name == null || headerImage == null) return null
    val hasPrice = finalPrice != null
    val isFree = !comingSoon && hasPrice && finalPrice == 0 && (discountPercent == null || discountPercent == 0)
    return GameInfo(
        appId = id,
        name = name,
        shortDescription = "",
        headerImage = headerImage,
        isFree = isFree,
        originalPrice = if (comingSoon) "" else if (originalPrice != null && originalPrice > 0) "¥ %.2f".format(originalPrice / 100.0) else "",
        finalPrice = when {
            comingSoon -> "未定价"
            !hasPrice -> "未定价"
            isFree -> "免费开玩"
            finalPrice!! > 0 -> "¥ %.2f".format(finalPrice / 100.0)
            else -> "未定价"
        },
        discountPercent = if (comingSoon) 0 else (discountPercent ?: 0),
        screenshots = emptyList(),
        publishers = emptyList(),
        releaseDate = "",
        comingSoon = comingSoon
    )
}
