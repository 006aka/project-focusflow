package com.example.myapplication.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Query

/** Public demo API, no key needed: https://dummyjson.com/docs/quotes */
interface QuotesApi {
    @GET("quotes")
    suspend fun getQuotes(
        @Query("limit") limit: Int,
        @Query("skip") skip: Int,
    ): QuotesResponseDto

    companion object {
        const val BASE_URL = "https://dummyjson.com/"
    }
}

/** Gson ignores Kotlin null safety, so every field is nullable and checked in the mapper. */
data class QuotesResponseDto(
    @SerializedName("quotes") val quotes: List<QuoteDto>?,
)

data class QuoteDto(
    @SerializedName("id") val id: Int?,
    @SerializedName("quote") val text: String?,
    @SerializedName("author") val author: String?,
)
