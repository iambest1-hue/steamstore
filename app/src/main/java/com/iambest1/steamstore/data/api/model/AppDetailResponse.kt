package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class AppDetailWrapper(
    val success: Boolean,
    val data: AppDetailData?
)

data class AppDetailData(
    @SerializedName("steam_appid") val steamAppId: Int,
    val type: String?,
    val name: String,
    @SerializedName("required_age") val requiredAge: Int?,
    @SerializedName("is_free") val isFree: Boolean,
    @SerializedName("short_description") val shortDescription: String,
    @SerializedName("detailed_description") val detailedDescription: String,
    @SerializedName("about_the_game") val aboutTheGame: String?,
    @SerializedName("supported_languages") val supportedLanguages: String?,
    val website: String?,
    @SerializedName("header_image") val headerImage: String,
    @SerializedName("price_overview") val priceOverview: PriceOverview?,
    val platforms: Platforms?,
    val metacritic: Metacritic?,
    val categories: List<Category>?,
    val genres: List<Genre>?,
    val screenshots: List<Screenshot>?,
    val movies: List<Movie>?,
    val recommendations: Recommendations?,
    val achievements: Achievements?,
    val developers: List<String>?,
    val publishers: List<String>?,
    @SerializedName("release_date") val releaseDate: ReleaseDate?,
    @SerializedName("pc_requirements") val pcRequirements: Requirements?,
    @SerializedName("content_descriptors") val contentDescriptors: ContentDescriptors?,
    val dlc: List<Int>?,
    @SerializedName("package_groups") val packageGroups: List<PackageGroup>?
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

data class Platforms(
    val windows: Boolean?,
    val mac: Boolean?,
    val linux: Boolean?
)

data class Metacritic(
    val score: Int?,
    val url: String?
)

data class Category(
    val id: Int?,
    val description: String?
)

data class Genre(
    val id: String?,
    val description: String?
)

data class Movie(
    val id: Int?,
    val name: String?,
    val thumbnail: String?,
    val webm: MovieFormat?,
    val mp4: MovieFormat?
)

data class MovieFormat(
    @SerializedName("480") val quality480: String?,
    val max: String?
)

data class Recommendations(
    val total: Int?
)

data class Achievements(
    val total: Int?,
    val highlighted: List<Achievement>?
)

data class Achievement(
    val name: String?,
    val path: String?
)

data class Requirements(
    val minimum: String?,
    val recommended: String?
)

data class ContentDescriptors(
    val ids: List<Int>?,
    val notes: String?
)

data class PackageGroup(
    val name: String?,
    val title: String?,
    val description: String?,
    @SerializedName("selection_text") val selectionText: String?,
    val subs: List<PackageSub>?
)

data class PackageSub(
    @SerializedName("packageid") val packageId: Int?,
    @SerializedName("percent_savings_text") val percentSavingsText: String?,
    @SerializedName("percent_savings") val percentSavings: Int?,
    @SerializedName("option_text") val optionText: String?,
    @SerializedName("option_description") val optionDescription: String?,
    @SerializedName("is_free_license") val isFreeLicense: Boolean?,
    @SerializedName("price_in_cents_with_discount") val priceInCentsWithDiscount: Int?
)
