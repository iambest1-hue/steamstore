package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class NewsResponse(
    val appnews: AppNews?
)

data class AppNews(
    val newsitems: List<SteamNewsItem>?
)

data class SteamNewsItem(
    val title: String?,
    val url: String?,
    val contents: String?,
    val date: Int?,
    @SerializedName("feed_label") val feedLabel: String?
)

data class PlayerCountResponse(
    val response: PlayerCountBody?
)

data class PlayerCountBody(
    @SerializedName("player_count") val playerCount: Int?
)
