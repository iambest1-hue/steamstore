package com.iambest1.steamstore.data.repository

import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.AppDetailData
import com.iambest1.steamstore.data.api.model.EditionInfo
import com.iambest1.steamstore.data.api.model.GameInfo
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GameRepository @Inject constructor(
    private val apiService: SteamApiService
) {
    suspend fun fetchGames(appIds: List<Int>): List<GameInfo> = coroutineScope {
        val results = mutableListOf<GameInfo>()
        val batches = appIds.chunked(3)

        for (batch in batches) {
            val batchResults = batch.map { appId ->
                async { fetchSingle(appId) }
            }.awaitAll().filterNotNull()
            results.addAll(batchResults)
            if (batch != batches.last()) {
                delay(500)
            }
        }
        results
    }

    suspend fun fetchGameDetail(appId: Int): GameInfo? {
        return fetchSingle(appId)
    }

    private suspend fun fetchSingle(appId: Int, retries: Int = 2): GameInfo? {
        repeat(retries) { attempt ->
            try {
                val response = apiService.getAppDetail(appId)
                val wrapper = response[appId.toString()]
                if (wrapper?.success == true && wrapper.data != null) {
                    return mapToGameInfo(wrapper.data)
                }
            } catch (e: Exception) {
                if (attempt < retries - 1) {
                    delay(1000L * (attempt + 1))
                }
            }
        }
        return null
    }

    private fun mapToGameInfo(data: AppDetailData): GameInfo {
        val price = data.priceOverview
        val comingSoon = data.releaseDate?.comingSoon ?: false
        return GameInfo(
            appId = data.steamAppId,
            name = data.name,
            shortDescription = data.shortDescription,
            headerImage = data.headerImage,
            isFree = !comingSoon && data.isFree,
            originalPrice = if (data.isFree || comingSoon) "" else (price?.initialFormatted ?: ""),
            finalPrice = when {
                comingSoon -> "未定价"
                data.isFree -> "免费开玩"
                price != null -> price.finalFormatted.ifEmpty { "未定价" }
                else -> "未定价"
            },
            discountPercent = price?.discountPercent ?: 0,
            screenshots = data.screenshots?.map { it.pathFull } ?: emptyList(),
            publishers = data.publishers ?: emptyList(),
            releaseDate = data.releaseDate?.date ?: "",
            comingSoon = data.releaseDate?.comingSoon ?: false,
            type = data.type ?: "",
            detailedDescription = data.aboutTheGame ?: data.detailedDescription,
            developers = data.developers ?: emptyList(),
            genres = data.genres?.mapNotNull { it.description } ?: emptyList(),
            categories = data.categories?.mapNotNull { it.description } ?: emptyList(),
            supportedLanguages = data.supportedLanguages?.let { raw ->
                val withBreaks = raw.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                stripHtml(withBreaks)
            } ?: "",
            website = data.website ?: "",
            metacriticScore = data.metacritic?.score ?: 0,
            recommendationCount = data.recommendations?.total ?: 0,
            achievementCount = data.achievements?.total ?: 0,
            pcRequirementsMin = stripHtml(data.pcRequirements?.minimum ?: ""),
            pcRequirementsRec = stripHtml(data.pcRequirements?.recommended ?: ""),
            platformWindows = data.platforms?.windows ?: false,
            platformMac = data.platforms?.mac ?: false,
            platformLinux = data.platforms?.linux ?: false,
            requiredAge = data.requiredAge ?: 0,
            editions = data.packageGroups?.flatMap { group ->
                group.subs?.map { sub ->
                    val finalCents = sub.priceInCentsWithDiscount ?: 0
                    val savingsText = sub.percentSavingsText?.trim() ?: ""
                    val discount = if (savingsText.isNotEmpty()) {
                        savingsText.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0
                    } else {
                        sub.percentSavings ?: 0
                    }
                    val rawOptionText = sub.optionText ?: ""
                    val originalFromHtml = Regex("discount_original_price[^>]*>([^<]+)<")
                        .find(rawOptionText)?.groupValues?.get(1)?.trim() ?: ""
                    val originalCents = if (discount > 0 && discount < 100) {
                        (finalCents * 100.0 / (100 - discount)).toInt()
                    } else 0
                    val originalFormatted = originalFromHtml.ifEmpty {
                        if (originalCents > 0) "¥ %.2f".format(originalCents / 100.0) else ""
                    }
                    val cleanName = stripHtml(rawOptionText)
                        .replace(Regex("¥[\\d,.]+"), "")
                        .replace(Regex("￥[\\d,.]+"), "")
                        .replace(Regex("\\s*-\\s*$"), "")
                        .trim()
                    EditionInfo(
                        packageId = sub.packageId ?: 0,
                        name = cleanName,
                        priceFormatted = if (finalCents > 0) "¥ %.2f".format(finalCents / 100.0) else "免费",
                        originalPriceFormatted = originalFormatted,
                        priceInCents = finalCents,
                        discountText = savingsText,
                        discountPercent = discount
                    )
                } ?: emptyList()
            } ?: emptyList(),
            dlcIds = data.dlc ?: emptyList()
        )
    }

    private fun stripHtml(html: String): String {
        return html.replace(Regex("<[^>]*>"), "").replace("&nbsp;", " ").replace("&amp;", "&").trim()
    }
}
