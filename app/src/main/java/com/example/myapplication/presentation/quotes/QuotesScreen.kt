package com.example.myapplication.presentation.quotes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.model.Quote
import com.example.myapplication.presentation.components.ContentStateLayout
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.MessageView
import com.example.myapplication.presentation.components.OfflineBanner
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun QuotesRoute(snackbar: SnackbarController, viewModel: QuotesViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    FocusScaffold(
        title = stringResource(R.string.nav_quotes),
        snackbar = snackbar,
        actions = {
            IconButton(onClick = viewModel::onRefresh, enabled = !state.isRefreshing) {
                Icon(painterResource(R.drawable.ic_refresh), stringResource(R.string.quotes_refresh))
            }
        },
    ) {
        ContentStateLayout(
            state = state.content,
            onRetry = viewModel::onRefresh,
            empty = {
                MessageView(
                    iconRes = R.drawable.ic_quote,
                    title = stringResource(R.string.quotes_empty_title),
                    text = stringResource(R.string.quotes_empty_text),
                    actionText = stringResource(R.string.quotes_refresh),
                    onAction = viewModel::onRefresh,
                )
            },
        ) { quotes ->
            Column(Modifier.fillMaxSize()) {
                OfflineBanner(state.isOffline, viewModel::onRefresh)
                AnimatedVisibility(visible = state.isRefreshing) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                QuoteList(quotes)
            }
        }
    }
}

@Composable
private fun QuoteList(quotes: List<Quote>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        items(quotes, key = { it.id }) { quote ->
            Card(Modifier.fillMaxWidth().animateItem()) {
                Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(quote.text, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = quote.author,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
