package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class AppDetailWrapper(
    val success: Boolean,
    val data: AppDetailData?
)

data class AppDetailData(
    @SerializedName("steam_appid") val steamAppId: Int,
    val name: String,
    @SerializedName("short_description") val shortDescription: String,
    @SerializedName("detailed_description") val detailedDescription: String,
    @SerializedName("header_image") val headerImage: String,
    @SerializedName("is_free") val isFree: Boolean,
    @SerializedName("price_overview") val priceOverview: PriceOverview?,
    val screenshots: List<Screenshot>?,
    val publishers: List<String>?,
    val developers: List<String>?,
    @SerializedName("release_date") val releaseDate: ReleaseDate?
)

data class PriceOverview(
    val currency: String,
    val initial: Int,
    @SerializedName("final") val finalPrice: Int,
    @SerializedName("discount_percent") val discountPercent: Int,
    @SerializedName("initial_formatted") val initialFormatted: String,
    @SerializedName("final_formatted") val finalFormatted: String
)

data class Screenshot(
    val id: Int,
    @SerializedName("path_thumbnail") val pathThumbnail: String,
    @SerializedName("path_full") val pathFull: String
)

data class ReleaseDate(
    @SerializedName("coming_soon") val comingSoon: Boolean,
    val date: String
)
