package com.example.myapplication.presentation.quotes

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.Quote
import com.example.myapplication.domain.repository.QuoteRepository
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.common.STOP_TIMEOUT_MILLIS
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuotesUiState(
    val content: ContentState<List<Quote>> = ContentState.Loading,
    val isRefreshing: Boolean = false,
    val isOffline: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

class QuotesViewModel(private val quoteRepository: QuoteRepository) : ViewModel() {

    private data class Refresh(
        val isRunning: Boolean = false,
        val isDone: Boolean = false,
        val error: AppException? = null,
        @StringRes val messageRes: Int? = null,
    )

    private val refresh = MutableStateFlow(Refresh())

    val uiState: StateFlow<QuotesUiState> =
        combine(quoteRepository.observeQuotes(), refresh) { quotes, refresh ->
            QuotesUiState(
                content = contentOf(quotes, refresh),
                isRefreshing = refresh.isRunning,
                isOffline = refresh.error is AppException.NoConnection,
                messageRes = refresh.messageRes,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), QuotesUiState())

    init {
        // Saved quotes are shown as they are. The first download happens only when there are none.
        viewModelScope.launch {
            if (quoteRepository.observeQuotes().first().isEmpty()) onRefresh()
        }
    }

    fun onRefresh() {
        if (refresh.value.isRunning) return
        refresh.value = Refresh(isRunning = true)
        launchCatching(
            onError = { error -> refresh.value = Refresh(error = error, messageRes = error.messageRes) },
        ) {
            quoteRepository.refreshQuotes()
            refresh.value = Refresh(isDone = true)
        }
    }

    fun onMessageShown() = refresh.update { it.copy(messageRes = null) }

    private fun contentOf(quotes: List<Quote>, refresh: Refresh): ContentState<List<Quote>> = when {
        quotes.isNotEmpty() -> ContentState.Content(quotes)
        refresh.error != null -> ContentState.Error(refresh.error.messageRes)
        refresh.isDone -> ContentState.Empty
        else -> ContentState.Loading
    }
}
