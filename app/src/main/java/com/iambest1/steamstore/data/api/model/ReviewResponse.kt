package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class ReviewResponse(
    val success: Int?,
    @SerializedName("query_summary") val querySummary: ReviewSummary?,
    val reviews: List<Review>?
)

data class ReviewSummary(
    @SerializedName("num_reviews") val numReviews: Int?,
    @SerializedName("review_score") val reviewScore: Int?,
    @SerializedName("review_score_desc") val reviewScoreDesc: String?,
    @SerializedName("total_positive") val totalPositive: Int?,
    @SerializedName("total_negative") val totalNegative: Int?,
    @SerializedName("total_reviews") val totalReviews: Int?
)

data class Review(
    @SerializedName("recommendationid") val recommendationId: String?,
    val author: ReviewAuthor?,
    val review: String?,
    @SerializedName("timestamp_created") val timestampCreated: Long?,
    @SerializedName("voted_up") val votedUp: Boolean?,
    val votes_up: Int?,
    @SerializedName("votes_funny") val votesFunny: Int?,
    @SerializedName("weighted_vote_score") val weightedVoteScore: Double?,
    @SerializedName("steam_purchase") val steamPurchase: Boolean?
)

data class ReviewAuthor(
    @SerializedName("steamid") val steamId: String?,
    @SerializedName("num_games_owned") val numGamesOwned: Int?,
    @SerializedName("num_reviews") val numReviews: Int?,
    @SerializedName("playtime_forever") val playtimeForever: Int?,
    @SerializedName("playtime_at_review") val playtimeAtReview: Int?
)
