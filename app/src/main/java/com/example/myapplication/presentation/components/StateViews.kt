package com.example.myapplication.presentation.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.example.myapplication.R
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.theme.Sizes
import com.example.myapplication.presentation.theme.Spacing

/** Chooses what to show for [state], so every screen handles loading, empty and error the same way. */
@Composable
fun <T> ContentStateLayout(
    state: ContentState<T>,
    onRetry: () -> Unit,
    empty: @Composable () -> Unit = {},
    content: @Composable (T) -> Unit,
) {
    when (state) {
        ContentState.Loading -> LoadingView()
        ContentState.Empty -> empty()
        is ContentState.Error -> MessageView(
            iconRes = R.drawable.ic_cloud_off,
            title = stringResource(R.string.error_title),
            text = stringResource(state.messageRes),
            actionText = stringResource(R.string.action_retry),
            onAction = onRetry,
        )
        is ContentState.Content -> content(state.data)
    }
}

@Composable
private fun LoadingView() {
    val description = stringResource(R.string.loading)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = description })
    }
}

/** Icon, text and an optional button. Used for both empty and error states. */
@Composable
fun MessageView(
    @DrawableRes iconRes: Int,
    title: String,
    text: String,
    actionText: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(Sizes.stateIcon),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionText != null) Button(onClick = onAction) { Text(actionText) }
    }
}
