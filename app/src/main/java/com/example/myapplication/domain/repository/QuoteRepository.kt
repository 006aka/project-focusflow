package com.example.myapplication.domain.repository

import com.example.myapplication.domain.model.Quote
import kotlinx.coroutines.flow.Flow

interface QuoteRepository {
    /** Quotes saved by the last successful [refreshQuotes]. */
    fun observeQuotes(): Flow<List<Quote>>

    /** Downloads a new set of quotes and replaces the saved one. */
    suspend fun refreshQuotes()
}
