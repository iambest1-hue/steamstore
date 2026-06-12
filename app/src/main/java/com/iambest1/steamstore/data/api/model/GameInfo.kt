package com.iambest1.steamstore.data.api.model

data class GameInfo(
    val appId: Int,
    val name: String,
    val englishName: String = "",
    val shortDescription: String,
    val headerImage: String,
    val isFree: Boolean,
    val originalPrice: String,
    val finalPrice: String,
    val discountPercent: Int,
    val screenshots: List<String>,
    val publishers: List<String>,
    val releaseDate: String,
    val comingSoon: Boolean = false,
    // Extended detail fields
    val type: String = "",
    val detailedDescription: String = "",
    val developers: List<String> = emptyList(),
    val genres: List<String> = emptyList(),
    val categories: List<String> = emptyList(),
    val supportedLanguages: String = "",
    val website: String = "",
    val metacriticScore: Int = 0,
    val recommendationCount: Int = 0,
    val achievementCount: Int = 0,
    val pcRequirementsMin: String = "",
    val pcRequirementsRec: String = "",
    val platformWindows: Boolean = false,
    val platformMac: Boolean = false,
    val platformLinux: Boolean = false,
    val requiredAge: Int = 0,
    val editions: List<EditionInfo> = emptyList(),
    val dlcIds: List<Int> = emptyList()
)

data class EditionInfo(
    val packageId: Int,
    val name: String,
    val priceFormatted: String,
    val originalPriceFormatted: String,
    val priceInCents: Int,
    val discountText: String,
    val discountPercent: Int
)
