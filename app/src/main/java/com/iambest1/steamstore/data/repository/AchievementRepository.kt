package com.iambest1.steamstore.data.repository

import com.google.gson.Gson
import com.iambest1.steamstore.data.api.SteamApiService
import com.iambest1.steamstore.data.api.model.GlobalAchievementResponse
import com.iambest1.steamstore.data.local.AchievementDao
import com.iambest1.steamstore.data.local.AchievementEntity
import com.iambest1.steamstore.data.local.OwnedGameDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

data class AchievementData(
    val name: String,
    val displayName: String,
    val description: String,
    val iconUrl: String,
    val globalPercent: Double
)

@Singleton
class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val ownedGameDao: OwnedGameDao,
    private val okHttpClient: OkHttpClient,
    private val apiService: SteamApiService
) {
    fun getAchievements(userId: Long, appId: Int): Flow<List<AchievementEntity>> {
        return achievementDao.getAchievements(userId, appId)
    }

    suspend fun initAndUpdateAchievements(userId: Long, appId: Int) {
        if (achievementDao.getCount(userId, appId) == 0) {
            fetchAndInitAchievements(userId, appId)
        }
        val game = ownedGameDao.getOwnedGame(userId, appId) ?: return
        tryUnlockAchievements(userId, appId, game.playTimeMinutes)
    }

    suspend fun tryUnlockAchievements(userId: Long, appId: Int, playTimeMinutes: Long) {
        val playHours = playTimeMinutes / 60.0
        val locked = achievementDao.getLockedAchievements(userId, appId)
        if (locked.isEmpty()) return

        for (achievement in locked) {
            val prob = (playHours / 100.0) * (achievement.globalPercent / 50.0)
            if (Random.nextDouble() < prob.coerceAtMost(0.95)) {
                achievementDao.unlock(userId, appId, achievement.name, System.currentTimeMillis())
            }
        }
    }

    private suspend fun fetchAndInitAchievements(userId: Long, appId: Int) {
        // 1. Get ALL achievement names from global API (reliable, complete list)
        val globalList = fetchGlobalAchievements(appId)
        if (globalList.isEmpty()) return

        // 2. Try to get display names / descriptions / icons from Community page
        val communityData = fetchCommunityAchievements(appId)
        val communityByName = communityData.associateBy { it.name }

        val entities = globalList.map { ga ->
            val community = communityByName[ga.name]
            AchievementEntity(
                userId = userId, appId = appId,
                name = ga.name,
                displayName = community?.displayName?.ifBlank { formatAchievementName(ga.name) }
                    ?: formatAchievementName(ga.name),
                description = community?.description ?: "",
                iconUrl = community?.iconUrl ?: "",
                globalPercent = ga.percent
            )
        }
        achievementDao.insertAll(entities)
    }

    private suspend fun fetchGlobalAchievements(appId: Int) = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.steampowered.com/ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2/?gameid=$appId"
            val request = Request.Builder().url(url).build()
            val body = okHttpClient.newCall(request).execute().body?.string() ?: return@withContext emptyList()
            val gson = Gson()
            gson.fromJson(body, GlobalAchievementResponse::class.java)
                ?.achievementpercentages?.achievements ?: emptyList()
        } catch (_: Exception) { emptyList() }
    }

    private suspend fun fetchCommunityAchievements(appId: Int) = withContext(Dispatchers.IO) {
        val list = mutableListOf<AchievementData>()
        try {
            val url = "https://steamcommunity.com/stats/$appId/achievements?l=schinese"
            val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
            val html = okHttpClient.newCall(request).execute().body?.string() ?: ""

            // Try g_rgAchievements JSON first
            val jsPattern = Regex("""g_rgAchievements\s*=\s*(\[[\s\S]*?\]);""")
            val jsMatch = jsPattern.find(html)
            if (jsMatch != null) {
                val json = jsMatch.groupValues[1]
                val gson = Gson()
                val parsed = try {
                    gson.fromJson(json, Array<CommunityAchievement>::class.java)?.toList()
                } catch (_: Exception) { emptyList() }
                parsed?.forEach { ca ->
                    list.add(AchievementData(
                        name = ca.name,
                        displayName = ca.displayName.ifBlank { ca.name_zh.ifBlank { ca.name } },
                        description = ca.description.ifBlank { ca.desc_zh },
                        iconUrl = ca.icon,
                        globalPercent = ca.percent
                    ))
                }
            }

            // Fallback: parse HTML rows
            if (list.isEmpty()) {
                val rows = html.split("achieveRow")
                    .filter { it.contains("<h3>") && it.contains("<h5>") }
                for (row in rows) {
                    val displayName = extractBetween(row, "<h3>", "</h3>").trim()
                    val description = extractBetween(row, "<h5>", "</h5>").trim()
                    val iconUrl = extractBetween(row, "<img src=\"", "\"")
                    val pctText = extractBetween(row, "achievePercent\">", "<").trim()
                    val globalPercent = pctText.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0
                    if (displayName.isNotBlank()) {
                        val internalName = displayName.replace(" ", "_").replace(Regex("[^A-Za-z0-9_]"), "")
                        list.add(AchievementData(internalName, displayName, description, iconUrl, globalPercent))
                    }
                }
            }
        } catch (_: Exception) { }
        list
    }

    private fun extractBetween(text: String, start: String, end: String): String {
        val startIdx = text.indexOf(start)
        if (startIdx == -1) return ""
        val contentStart = startIdx + start.length
        val endIdx = text.indexOf(end, contentStart)
        return if (endIdx == -1) text.substring(contentStart) else text.substring(contentStart, endIdx)
    }

    companion object {
        fun formatAchievementName(name: String): String {
            if (name.matches(Regex("^\\d+$"))) return "成就 $name"
            val numMatch = Regex("""(\d+)(?:_\d+)?$""").find(name)
            if (numMatch != null && name.contains(Regex("""^(NEW_)?ACHIEVEMENT""", RegexOption.IGNORE_CASE))) {
                return "成就 ${numMatch.groupValues[0].replace("_", ".")}"
            }
            val cleaned = name
                .replace(Regex("^(NEW_|ACH_|FEAT_|TF_)"), "")
                .split("_")
                .joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
            return if (cleaned.isNotBlank()) cleaned else name
        }
    }
}

private data class CommunityAchievement(
    val name: String = "",
    val displayName: String = "",
    val description: String = "",
    val icon: String = "",
    val percent: Double = 0.0,
    val name_zh: String = "",
    val desc_zh: String = ""
)
