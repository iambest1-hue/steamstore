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

@Singleton
class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val ownedGameDao: OwnedGameDao,
    private val apiService: SteamApiService,
    private val okHttpClient: OkHttpClient
) {
    private val gson = Gson()

    fun getAchievements(userId: Long, appId: Int): Flow<List<AchievementEntity>> {
        return achievementDao.getAchievements(userId, appId)
    }

    suspend fun initAndUpdateAchievements(userId: Long, appId: Int) {
        if (achievementDao.getCount(userId, appId) == 0) {
            fetchAndInitAchievements(userId, appId)
        } else {
            // Refresh display names on existing achievements
            val highlighted = fetchHighlighted(appId)
            if (highlighted.isNotEmpty()) {
                // Re-insert to refresh names via REPLACE strategy
                val existing = achievementDao.getAllAchievements(userId, appId)
                val updated = existing.map { old ->
                    val hl = highlighted[old.name]
                    old.copy(
                        displayName = hl?.second ?: formatAchievementName(old.name),
                        iconUrl = hl?.first ?: old.iconUrl
                    )
                }
                achievementDao.insertAll(updated)
            }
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
        val globalList = fetchGlobalAchievements(appId)
        if (globalList.isEmpty()) return

        val highlighted = fetchHighlighted(appId)

        val entities = globalList.map { ga ->
            val hl = highlighted[ga.name]
            AchievementEntity(
                userId = userId,
                appId = appId,
                name = ga.name,
                displayName = hl?.second ?: formatAchievementName(ga.name),
                iconUrl = hl?.first ?: "",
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
            gson.fromJson(body, GlobalAchievementResponse::class.java)
                ?.achievementpercentages?.achievements ?: emptyList()
        } catch (_: Exception) { emptyList() }
    }

    private suspend fun fetchHighlighted(appId: Int): Map<String, Pair<String, String>> {
        return try {
            val response = apiService.getAppDetail(appId)
            val data = response[appId.toString()]?.data ?: return emptyMap()
            data.achievements?.highlighted?.associate {
                (it.name ?: "") to Pair(it.path ?: "", it.name ?: "")
            } ?: emptyMap()
        } catch (_: Exception) { emptyMap() }
    }

    companion object {
        fun formatAchievementName(name: String): String {
            // Pure numbers like "1", "2", "3"
            if (name.matches(Regex("^\\d+$"))) return "成就 $name"

            // Patterns like NEW_ACHIEVEMENT_1_0 or ACHIEVEMENT_10
            val numMatch = Regex("""(\d+)(?:_\d+)?$""").find(name)
            if (numMatch != null && name.contains(Regex("""^(NEW_)?ACHIEVEMENT""", RegexOption.IGNORE_CASE))) {
                return "成就 ${numMatch.groupValues[0].replace("_", ".")}"
            }

            // Patterns like FEAT_SURVIVE or ACH_WIN_ONE_GAME
            val cleaned = name
                .replace(Regex("^(NEW_|ACH_|FEAT_|TF_)"), "")
                .split("_")
                .joinToString(" ") { it.lowercase().replaceFirstChar { c -> c.uppercase() } }
            return if (cleaned.isNotBlank()) cleaned else name
        }
    }
}
