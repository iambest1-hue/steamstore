package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class GlobalAchievementResponse(
    val achievementpercentages: AchievementPercentages?
)

data class AchievementPercentages(
    val achievements: List<GlobalAchievement>?
)

data class GlobalAchievement(
    val name: String,
    val percent: Double
)
