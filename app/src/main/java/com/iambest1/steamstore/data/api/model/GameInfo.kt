package com.iambest1.steamstore.data.api.model

data class GameInfo(
    val appId: Int,
    val name: String,
    val shortDescription: String,
    val headerImage: String,
    val isFree: Boolean,
    val originalPrice: String,
    val finalPrice: String,
    val discountPercent: Int,
    val screenshots: List<String>,
    val publishers: List<String>,
    val releaseDate: String
)
