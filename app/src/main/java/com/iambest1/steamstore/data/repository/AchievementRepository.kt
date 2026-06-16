package com.iambest1.steamstore.data.repository

import android.text.Html
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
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

data class UnlockedAchievementRecord(
    val appId: Int,
    val gameName: String,
    val gameHeaderImage: String,
    val achievementName: String,
    val achievementDisplayName: String,
    val achievementDescription: String,
    val achievementIconUrl: String,
    val unlockTime: Long
)

internal data class AchievementMetadataResult(
    val achievements: List<AchievementData>,
    val hasApiNames: Boolean
)

@Singleton
class AchievementRepository @Inject constructor(
    private val achievementDao: AchievementDao,
    private val ownedGameDao: OwnedGameDao,
    private val okHttpClient: OkHttpClient
) {
    fun getAchievements(userId: Long, appId: Int): Flow<List<AchievementEntity>> {
        return achievementDao.getAchievements(userId, appId)
    }

    suspend fun getUnlockedRecords(userId: Long): List<UnlockedAchievementRecord> {
        val unlocked = achievementDao.getUnlockedAchievements(userId)
        if (unlocked.isEmpty()) return emptyList()
        val games = ownedGameDao.getGamesByUserOnce(userId).associateBy { it.appId }
        return unlocked.map { a ->
            val game = games[a.appId]
            UnlockedAchievementRecord(
                appId = a.appId,
                gameName = game?.name ?: "未知游戏",
                gameHeaderImage = game?.headerImage ?: "",
                achievementName = a.name,
                achievementDisplayName = a.displayName.ifBlank { a.name },
                achievementDescription = a.description,
                achievementIconUrl = a.iconUrl,
                unlockTime = a.unlockTime
            )
        }
    }

    suspend fun initAndUpdateAchievements(userId: Long, appId: Int) {
        if (achievementDao.getCount(userId, appId) == 0) {
            fetchAndInitAchievements(userId, appId)
        } else {
            refreshAchievementMetadata(userId, appId)
        }

        val game = ownedGameDao.getOwnedGame(userId, appId) ?: return
        tryUnlockAchievements(userId, appId, game.playTimeMinutes)
    }

    suspend fun tryUnlockAchievements(userId: Long, appId: Int, playTimeMinutes: Long) {
        val locked = achievementDao.getLockedAchievements(userId, appId)
        if (locked.isEmpty()) return

        val totalCount = achievementDao.getCount(userId, appId)
        if (totalCount == 0) return

        val unlockedCount = totalCount - locked.size
        val unlockedRatio = unlockedCount.toDouble() / totalCount

        // Time factor: grows with playtime, asymptotes to 1
        val timeFactor = 1.0 - kotlin.math.exp(-playTimeMinutes / 200.0)

        // Completion factor: squared decay — the last few achievements are very hard
        val completionFactor = 1.0 - unlockedRatio * unlockedRatio

        val probability = 0.05 * timeFactor * completionFactor

        if (Random.nextDouble() < probability) {
            val achievement = locked.random()
            achievementDao.unlock(userId, appId, achievement.name, System.currentTimeMillis())
            achievementDao.trimExcessUnlocked(userId)
        }
    }

    private suspend fun fetchAndInitAchievements(userId: Long, appId: Int) {
        val achievements = fetchAchievementData(appId)
        if (achievements.isEmpty()) return

        val entities = achievements.map { data ->
            AchievementEntity(
                userId = userId,
                appId = appId,
                name = data.name,
                displayName = data.displayName.ifBlank { formatAchievementName(data.name) },
                description = data.description,
                iconUrl = data.iconUrl,
                globalPercent = data.globalPercent
            )
        }
        achievementDao.insertAll(entities)
    }

    private suspend fun refreshAchievementMetadata(userId: Long, appId: Int) {
        val achievements = fetchAchievementData(appId)
        if (achievements.isEmpty()) return

        upsertAchievementsPreservingProgress(userId, appId, achievements)
    }

    private suspend fun upsertAchievementsPreservingProgress(
        userId: Long,
        appId: Int,
        achievements: List<AchievementData>
    ) {
        val existing = achievementDao.getAllAchievements(userId, appId)
        val existingByName = existing.associateBy { it.name }
        val existingByDisplayName = existing
            .filter { it.displayName.isNotBlank() }
            .groupBy { normalizeAchievementText(it.displayName) }

        val duplicateNamesToDelete = mutableSetOf<String>()
        val entities = achievements.map { data ->
            val sameName = existingByName[data.name]
            val sameDisplayName = existingByDisplayName[normalizeAchievementText(data.displayName)]
                ?.firstOrNull { it.name != data.name }
            val progressSource = listOfNotNull(sameName, sameDisplayName)
                .maxWithOrNull(
                    compareBy<AchievementEntity> { if (it.unlocked) 1 else 0 }
                        .thenBy { it.unlockTime }
                )

            if (sameName != null && sameDisplayName != null) {
                duplicateNamesToDelete += sameDisplayName.name
            }

            AchievementEntity(
                userId = userId,
                appId = appId,
                name = data.name,
                displayName = data.displayName.ifBlank { sameName?.displayName ?: formatAchievementName(data.name) },
                description = data.description.ifBlank { sameName?.description ?: "" },
                iconUrl = data.iconUrl.ifBlank { sameName?.iconUrl ?: "" },
                globalPercent = if (data.globalPercent > 0.0) data.globalPercent else sameName?.globalPercent ?: 0.0,
                unlocked = progressSource?.unlocked ?: false,
                unlockTime = progressSource?.unlockTime ?: 0
            )
        }

        achievementDao.insertAll(entities)
        if (duplicateNamesToDelete.isNotEmpty()) {
            achievementDao.deleteByNames(userId, appId, duplicateNamesToDelete.toList())
        }
    }

    private suspend fun fetchAchievementData(appId: Int): List<AchievementData> {
        val globalPercentByName = fetchGlobalAchievements(appId).associateBy { it.name }
        val metadata = fetchAchievementMetadata(appId)

        if (metadata.achievements.isEmpty()) {
            return globalPercentByName.values.map { ga ->
                AchievementData(ga.name, formatAchievementName(ga.name), "", "", ga.percent)
            }
        }

        val merged = metadata.achievements
            .distinctBy { it.name }
            .map { data ->
                data.copy(globalPercent = globalPercentByName[data.name]?.percent ?: data.globalPercent)
            }

        // HTML fallback rows do not expose Steam API names. Appending the global API list in
        // that case creates duplicate internal-ID achievements with no name, description, or icon.
        if (!metadata.hasApiNames) return merged

        val metadataNames = merged.map { it.name }.toSet()
        return merged + globalPercentByName.values
            .filter { it.name !in metadataNames }
            .map { ga -> AchievementData(ga.name, formatAchievementName(ga.name), "", "", ga.percent) }
    }

    private suspend fun fetchAchievementMetadata(appId: Int): AchievementMetadataResult {
        // GetSchemaForGame would be the cleanest source but it requires a Steam Web API key,
        // which this client intentionally does not embed. The community achievements page is the
        // key-free source that still provides localized names, descriptions and icons.
        return fetchCommunityAchievements(appId)
    }

    private suspend fun fetchGlobalAchievements(appId: Int) = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.steampowered.com/ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2/?gameid=$appId"
            val request = Request.Builder().url(url).build()
            val body = okHttpClient.newCall(request).execute().body?.string() ?: return@withContext emptyList()
            Gson().fromJson(body, GlobalAchievementResponse::class.java)
                ?.achievementpercentages?.achievements ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private suspend fun fetchCommunityAchievements(appId: Int) = withContext(Dispatchers.IO) {
        try {
            val url = "https://steamcommunity.com/stats/$appId/achievements/?l=schinese"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", STEAM_USER_AGENT)
                .build()
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) return@withContext AchievementMetadataResult(emptyList(), hasApiNames = false)
            val html = response.body?.string() ?: ""
            parseCommunityAchievements(html, appId)
        } catch (_: Exception) {
            AchievementMetadataResult(emptyList(), hasApiNames = false)
        }
    }

    /**
     * Pure HTML parser for the Steam community achievements page. Kept side-effect free so it can be
     * unit-tested with a saved HTML fixture. Prefers the embedded `g_rgAchievements` JSON (real API
     * names) and falls back to attribute-tolerant HTML row parsing (localized name/description/icon).
     */
    internal fun parseCommunityAchievements(html: String, appId: Int): AchievementMetadataResult {
        val scriptJson = extractJsAssignmentValue(html, "g_rgAchievements")
        if (scriptJson != null) {
            val fromJson = parseAchievementsJson(scriptJson, appId)
            if (fromJson.isNotEmpty()) {
                return AchievementMetadataResult(fromJson.distinctBy { it.name }, hasApiNames = true)
            }
        }

        val list = mutableListOf<AchievementData>()
        for (row in splitAchievementRows(html)) {
            val displayName = decodeHtml(stripTags(extractTag(row, "h3")))
            if (displayName.isBlank()) continue
            val description = decodeHtml(stripTags(extractTag(row, "h5")))
            val iconUrl = extractFirstImageUrl(row)
            val globalPercent = ACHIEVE_PERCENT_REGEX.find(row)
                ?.groupValues?.getOrNull(1)
                ?.replace(",", "")
                ?.toDoubleOrNull() ?: 0.0
            list.add(
                AchievementData(
                    name = stableCommunityName(displayName, iconUrl),
                    displayName = displayName,
                    description = description,
                    iconUrl = iconUrl,
                    globalPercent = globalPercent
                )
            )
        }

        return AchievementMetadataResult(list.distinctBy { it.name }, hasApiNames = false)
    }

    private fun splitAchievementRows(html: String): List<String> {
        val matches = ACHIEVE_ROW_REGEX.findAll(html).map { it.range.first }.toList()
        if (matches.isEmpty()) return emptyList()
        return matches.mapIndexed { index, start ->
            val end = matches.getOrNull(index + 1) ?: html.length
            html.substring(start, end)
        }.filter { it.contains("<h3", ignoreCase = true) }
    }

    private fun extractTag(html: String, tag: String): String {
        val regex = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return regex.find(html)?.groupValues?.getOrNull(1).orEmpty()
    }

    /**
     * Stable, language-independent internal id. The community page does not expose Steam API names,
     * so we synthesize one from the icon hash + display name. Both are stable across refreshes, so
     * the entity primary key stays constant and unlock progress is preserved by
     * [upsertAchievementsPreservingProgress].
     */
    private fun stableCommunityName(displayName: String, iconUrl: String): String {
        val iconHash = iconUrl.substringAfterLast('/').substringBeforeLast('.')
        return "c_" + stableHashHex("$displayName|$iconHash")
    }

    private fun stableHashHex(value: String): String {
        var hash = -0x7ee3623bL and 0xFFFFFFFFL // FNV-1a 32-bit offset basis
        for (char in value) {
            hash = (hash xor char.code.toLong()) and 0xFFFFFFFFL
            hash = (hash * 0x01000193L) and 0xFFFFFFFFL
        }
        return hash.toString(16).padStart(8, '0')
    }

    private fun parseAchievementsJson(json: String, appId: Int): List<AchievementData> {
        return try {
            val root = JsonParser.parseString(json)
            when {
                root.isJsonArray -> root.asJsonArray.mapNotNull { element ->
                    element.takeIf { it.isJsonObject }?.asJsonObject?.let { achievementFromJson(it, null, appId) }
                }
                root.isJsonObject -> parseAchievementsObject(root.asJsonObject, appId)
                else -> emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseAchievementsObject(root: JsonObject, appId: Int): List<AchievementData> {
        root.getAsJsonArrayOrNull("achievements")?.let { array ->
            return array.mapNotNull { element ->
                element.takeIf { it.isJsonObject }?.asJsonObject?.let { achievementFromJson(it, null, appId) }
            }
        }

        return root.entrySet().mapNotNull { (key, value) ->
            value.takeIf { it.isJsonObject }?.asJsonObject?.let { achievementFromJson(it, key, appId) }
        }
    }

    private fun achievementFromJson(obj: JsonObject, fallbackName: String?, appId: Int): AchievementData? {
        val apiName = firstString(obj, "name", "apiname", "apiName", "APIName", "strID", "id")
            .ifBlank { fallbackName.orEmpty() }
        if (apiName.isBlank()) return null

        val displayName = firstString(
            obj,
            "displayName",
            "display_name",
            "localized_name",
            "name_zh",
            "strName",
            "title"
        ).ifBlank { apiName }
        val description = firstString(obj, "description", "desc", "desc_zh", "strDescription")
        val rawIcon = firstString(
            obj,
            "icon", "iconUrl", "icon_url", "strImage", "image",
            "iconClosed", "iconOpen", "icon_closed",
            "icongray", "iconGray", "strIcon"
        )
        val icon = resolveIconUrl(rawIcon, appId)
        val percent = firstDouble(obj, "percent", "percentage", "globalPercent", "flPercent", "global_percent")

        return AchievementData(
            name = apiName,
            displayName = decodeHtml(displayName),
            description = decodeHtml(description),
            iconUrl = icon,
            globalPercent = percent
        )
    }

    private fun extractJsAssignmentValue(text: String, variableName: String): String? {
        var searchStart = 0
        loop@ while (searchStart < text.length) {
            val variableIndex = text.indexOf(variableName, searchStart)
            if (variableIndex == -1) return null

            val equalsIndex = text.indexOf('=', variableIndex + variableName.length)
            if (equalsIndex == -1) return null

            var valueStart = equalsIndex + 1
            while (valueStart < text.length && text[valueStart].isWhitespace()) valueStart++
            if (valueStart >= text.length) return null

            if (text.startsWith("JSON.parse", valueStart)) {
                val parsed = extractJsonParseArgument(text, valueStart)
                if (parsed != null) return parsed
            }

            val opening = text[valueStart]
            val closing = when (opening) {
                '[' -> ']'
                '{' -> '}'
                else -> {
                    searchStart = variableIndex + variableName.length
                    continue@loop
                }
            }

            var depth = 0
            var inString = false
            var quote = '\u0000'
            var escaped = false
            for (i in valueStart until text.length) {
                val c = text[i]
                if (inString) {
                    when {
                        escaped -> escaped = false
                        c == '\\' -> escaped = true
                        c == quote -> inString = false
                    }
                    continue
                }

                when (c) {
                    '\'', '"' -> {
                        inString = true
                        quote = c
                    }
                    opening -> depth++
                    closing -> {
                        depth--
                        if (depth == 0) return text.substring(valueStart, i + 1)
                    }
                }
            }
            return null
        }
        return null
    }

    private fun extractJsonParseArgument(text: String, jsonParseStart: Int): String? {
        val openParen = text.indexOf('(', jsonParseStart)
        if (openParen == -1) return null

        var quoteIndex = openParen + 1
        while (quoteIndex < text.length && text[quoteIndex].isWhitespace()) quoteIndex++
        if (quoteIndex >= text.length || (text[quoteIndex] != '\'' && text[quoteIndex] != '"')) return null

        val quote = text[quoteIndex]
        var escaped = false
        for (i in quoteIndex + 1 until text.length) {
            val c = text[i]
            when {
                escaped -> escaped = false
                c == '\\' -> escaped = true
                c == quote -> {
                    val quoted = text.substring(quoteIndex, i + 1)
                    return Gson().fromJson(quoted, String::class.java)
                }
            }
        }
        return null
    }

    private fun JsonObject.getAsJsonArrayOrNull(name: String) =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun firstString(obj: JsonObject, vararg keys: String): String {
        for (key in keys) {
            val value = obj.get(key) ?: continue
            val string = value.asStringOrEmpty()
            if (string.isNotBlank()) return string
        }
        return ""
    }

    private fun firstDouble(obj: JsonObject, vararg keys: String): Double {
        for (key in keys) {
            val value = obj.get(key) ?: continue
            val number = value.asDoubleOrNull()
            if (number != null) return number
        }
        return 0.0
    }

    private fun JsonElement.asStringOrEmpty(): String {
        return try {
            if (isJsonPrimitive) asString else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun JsonElement.asDoubleOrNull(): Double? {
        return try {
            if (!isJsonPrimitive) return null
            if (asJsonPrimitive.isNumber) {
                asDouble
            } else {
                asString.replace(Regex("[^0-9.]"), "").toDoubleOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun stripTags(value: String): String {
        return value.replace(Regex("<[^>]*>"), "")
    }

    private fun decodeHtml(value: String): String {
        return Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY).toString().trim()
    }

    private fun extractFirstImageUrl(row: String): String {
        val raw = Regex(
            """<img[^>]+(?:data-src|data-original|src)=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        ).find(row)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        return normalizeIconUrl(raw)
    }

    private fun normalizeIconUrl(url: String): String {
        if (url.isBlank()) return ""
        return when {
            url.startsWith("http", ignoreCase = true) -> url
            url.startsWith("//") -> "https:$url"
            url.startsWith("/") -> "https://steamcommunity.com$url"
            else -> url
        }
    }

    /**
     * `g_rgAchievements` sometimes stores only the icon hash rather than a full URL. When the value
     * is a bare hash, expand it to the Steam community CDN path for the given app.
     */
    private fun resolveIconUrl(rawIcon: String, appId: Int): String {
        if (rawIcon.isBlank()) return ""
        val isBareHash = !rawIcon.contains('/') && !rawIcon.contains(' ')
        if (isBareHash) {
            val hash = rawIcon.substringBeforeLast('.')
            return "https://cdn.cloudflare.steamstatic.com/steamcommunity/public/images/apps/$appId/$hash.jpg"
        }
        return normalizeIconUrl(rawIcon)
    }

    private fun normalizeAchievementText(value: String): String {
        return value.trim().lowercase()
    }

    companion object {
        private const val STEAM_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"

        private val ACHIEVE_ROW_REGEX = Regex("""class\s*=\s*["'][^"']*achieveRow""", RegexOption.IGNORE_CASE)
        private val ACHIEVE_PERCENT_REGEX =
            Regex("""achievePercent[^>]*>\s*([0-9][0-9.,]*)\s*%""", RegexOption.IGNORE_CASE)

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
