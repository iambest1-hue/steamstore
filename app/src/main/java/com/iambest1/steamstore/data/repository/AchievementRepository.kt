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

    suspend fun loadMoreAchievements(userId: Long, appId: Int): Int {
        val existingNames = achievementDao.getAllAchievements(userId, appId).map { it.name }.toSet()
        val fullList = fetchGlobalAchievements(appId)
        val newOnes = fullList.filter { it.name !in existingNames }
        if (newOnes.isEmpty()) return 0

        val entities = newOnes.map { ga ->
            AchievementEntity(
                userId = userId, appId = appId,
                name = ga.name,
                displayName = formatAchievementName(ga.name),
                description = "",
                iconUrl = "",
                globalPercent = ga.percent
            )
        }
        achievementDao.insertAll(entities)
        return entities.size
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
        // Parse community page HTML rows (proper Chinese names, fewer but correct)
        var achievements = fetchCommunityAchievements(appId)

        if (achievements.isEmpty()) {
            // Fallback: global API with formatted names
            achievements = fetchGlobalAchievements(appId).map { ga ->
                AchievementData(ga.name, formatAchievementName(ga.name), "", "", ga.percent)
            }.toMutableList()
        }

        if (achievements.isEmpty()) return

        val entities = achievements.map { data ->
            AchievementEntity(
                userId = userId, appId = appId,
                name = data.name,
                displayName = data.displayName.ifBlank { formatAchievementName(data.name) },
                description = data.description,
                iconUrl = data.iconUrl,
                globalPercent = data.globalPercent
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
            val request = Request.Builder().url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) return@withContext emptyList<AchievementData>()
            val html = response.body?.string() ?: ""

            // Parse achievement HTML rows (first batch with proper Chinese names/descriptions/icons)
            val rows = html.split("achieveRow")
                .filter { it.contains("<h3>") && it.contains("<h5>") }
            for (row in rows) {
                val displayName = extractBetween(row, "<h3>", "</h3>").trim()
                val description = extractBetween(row, "<h5>", "</h5>").trim()
                val iconUrl = extractBetween(row, "<img src=\"", "\"")
                val pctText = extractBetween(row, "achievePercent\">", "<").trim()
                val globalPercent = pctText.replace(Regex("[^0-9.]"), "").toDoubleOrNull() ?: 0.0

                if (displayName.isNotBlank()) {
                    val internalName = displayName.replace(" ", "_")
                        .replace(Regex("[^A-Za-z0-9_]"), "")
                    list.add(AchievementData(internalName, displayName, description, iconUrl, globalPercent))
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
