package com.example.myapplication.presentation.timer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.model.CountdownTimer
import com.example.myapplication.domain.model.Quote
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.components.ConfirmDialog
import com.example.myapplication.presentation.components.ContentStateLayout
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.NotificationPermissionCard
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

private val MaxRingSize = 260.dp
private val RingStroke = 10.dp

@Composable
fun TimerRoute(
    snackbar: SnackbarController,
    onBack: () -> Unit,
    viewModel: TimerViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isLeaveDialogOpen by rememberSaveable { mutableStateOf(false) }
    val isStarted = (state.content as? ContentState.Content)?.data?.timer?.isStarted == true
    val mustConfirmExit = isStarted && !state.isFinished

    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    LaunchedEffect(state.isFinished) { if (state.isFinished) onBack() }
    BackHandler(enabled = mustConfirmExit) { isLeaveDialogOpen = true }

    FocusScaffold(
        title = stringResource(R.string.timer_title),
        snackbar = snackbar,
        onBack = { if (mustConfirmExit) isLeaveDialogOpen = true else onBack() },
    ) {
        ContentStateLayout(state = state.content, onRetry = viewModel::onRetry) { content ->
            TimerLayout(
                content = content,
                isSaving = state.isSaving,
                onStart = viewModel::onStart,
                onPause = viewModel::onPause,
                onFinish = viewModel::onFinish,
            )
        }
    }

    if (isLeaveDialogOpen) {
        ConfirmDialog(
            title = stringResource(R.string.timer_leave_title),
            text = stringResource(R.string.timer_leave_text),
            confirmText = stringResource(R.string.timer_leave_confirm),
            onConfirm = {
                isLeaveDialogOpen = false
                onBack()
            },
            onDismiss = { isLeaveDialogOpen = false },
        )
    }
}

/** Portrait: everything in one column. Landscape: the ring on the left, controls on the right. */
@Composable
private fun TimerLayout(
    content: TimerContent,
    isSaving: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onFinish: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val ringSize = min(MaxRingSize, min(maxWidth, maxHeight) - Spacing.xl)
        val controls = @Composable {
            TimerControls(content.timer, isSaving, onStart, onPause, onFinish)
            NotificationPermissionCard()
            content.quote?.let { QuoteText(it) }
        }
        if (maxWidth > maxHeight) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = Spacing.m),
                horizontalArrangement = Arrangement.spacedBy(Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TimerRing(content.timer, ringSize)
                ScrollableColumn(Modifier.weight(1f)) {
                    TaskTitle(content.taskTitle)
                    controls()
                }
            }
        } else {
            ScrollableColumn(Modifier.fillMaxSize()) {
                TaskTitle(content.taskTitle)
                TimerRing(content.timer, ringSize)
                controls()
            }
        }
    }
}

@Composable
private fun ScrollableColumn(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}

@Composable
private fun TaskTitle(title: String) {
    Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
}

@Composable
private fun TimerRing(timer: CountdownTimer, size: Dp) {
    val progress by animateFloatAsState(targetValue = timer.progress, label = "timer progress")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize(),
            strokeWidth = RingStroke,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Text(
            text = stringResource(R.string.timer_format, timer.remainingSeconds / 60, timer.remainingSeconds % 60),
            style = MaterialTheme.typography.displayMedium,
        )
    }
}

@Composable
private fun TimerControls(
    timer: CountdownTimer,
    isSaving: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onFinish: () -> Unit,
) {
    if (timer.isFinished) {
        Text(
            text = stringResource(R.string.timer_time_is_up),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
        when {
            timer.isRunning -> Button(onClick = onPause, enabled = !isSaving) {
                Icon(painterResource(R.drawable.ic_pause), contentDescription = null)
                Text(stringResource(R.string.timer_pause))
            }
            !timer.isFinished -> Button(onClick = onStart, enabled = !isSaving) {
                Icon(painterResource(R.drawable.ic_play), contentDescription = null)
                Text(stringResource(if (timer.isStarted) R.string.timer_resume else R.string.timer_start))
            }
        }
        if (timer.isStarted) {
            OutlinedButton(onClick = onFinish, enabled = !isSaving) { Text(stringResource(R.string.timer_finish)) }
        }
    }
}

@Composable
private fun QuoteText(quote: Quote) {
    Text(
        text = stringResource(R.string.quote_with_author, quote.text, quote.author),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
