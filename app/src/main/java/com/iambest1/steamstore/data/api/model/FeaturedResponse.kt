package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class FeaturedResponse(
    @SerializedName("large_capsules") val largeCapsules: List<FeaturedGame>?,
    @SerializedName("featured_win") val featuredWin: List<FeaturedGame>?
)

data class FeaturedCategoriesResponse(
    val specials: FeaturedCategory?,
    @SerializedName("new_releases") val newReleases: FeaturedCategory?,
    @SerializedName("top_sellers") val topSellers: FeaturedCategory?,
    @SerializedName("coming_soon") val comingSoon: FeaturedCategory?
)

data class FeaturedCategory(
    val id: String?,
    val name: String?,
    val items: List<FeaturedGame>?
)

data class FeaturedGame(
    val id: Int,
    val name: String?,
    val discounted: Boolean?,
    @SerializedName("discount_percent") val discountPercent: Int?,
    @SerializedName("original_price") val originalPrice: Int?,
    @SerializedName("final_price") val finalPrice: Int?,
    val currency: String?,
    @SerializedName("header_image") val headerImage: String?,
    @SerializedName("small_capsule_image") val smallCapsuleImage: String?,
    @SerializedName("large_capsule_image") val largeCapsuleImage: String?
)
