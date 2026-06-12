package com.iambest1.steamstore.data.api

import com.iambest1.steamstore.data.api.model.AppDetailWrapper
import com.iambest1.steamstore.data.api.model.SearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface SteamApiService {

    @GET("api/appdetails")
    suspend fun getAppDetail(
        @Query("appids") appId: Int,
        @Query("cc") cc: String = "cn",
        @Query("l") language: String = "schinese"
    ): Map<String, AppDetailWrapper>

    @GET("api/storesearch/")
    suspend fun searchGames(
        @Query("term") term: String,
        @Query("cc") cc: String = "cn",
        @Query("l") language: String = "schinese"
    ): SearchResponse
}
