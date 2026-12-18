package com.example.myapplication.data.repository

import com.example.myapplication.data.common.appCall
import com.example.myapplication.data.local.QuoteDao
import com.example.myapplication.data.remote.QuotesApi
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.Quote
import com.example.myapplication.domain.repository.QuoteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** Cache strategy: the screen always reads Room, the network only refreshes it. */
class QuoteRepositoryImpl(
    private val api: QuotesApi,
    private val quoteDao: QuoteDao,
    private val ioDispatcher: CoroutineDispatcher,
) : QuoteRepository {

    override fun observeQuotes(): Flow<List<Quote>> =
        quoteDao.observeAll().map { quotes -> quotes.map { it.toDomain() } }.flowOn(ioDispatcher)

    override suspend fun refreshQuotes() = withContext(ioDispatcher) {
        appCall {
            val response = api.getQuotes(limit = PAGE_SIZE, skip = Random.nextInt(MAX_SKIP))
            val quotes = response.quotes.orEmpty().mapNotNull { it.toEntityOrNull() }
            // An empty answer must not wipe the cache.
            if (quotes.isEmpty()) throw AppException.Unknown()
            quoteDao.replaceAll(quotes)
        }
    }

    private companion object {
        const val PAGE_SIZE = 30

        /** The API has about 1450 quotes. A random offset gives a new set on every refresh. */
        const val MAX_SKIP = 1_400
    }
}
