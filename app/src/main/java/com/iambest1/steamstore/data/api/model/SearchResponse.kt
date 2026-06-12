package com.iambest1.steamstore.data.api.model

import com.google.gson.annotations.SerializedName

data class SearchResponse(
    val total: Int,
    val items: List<SearchItem>?
)

data class SearchItem(
    val type: String,
    val name: String,
    val id: Int,
    @SerializedName("tiny_image") val tinyImage: String,
    val price: SearchPrice?
)

data class SearchPrice(
    val currency: String,
    @SerializedName("final") val finalPrice: Int,
    val initial: Int,
    @SerializedName("discount_percent") val discountPercent: Int
)
