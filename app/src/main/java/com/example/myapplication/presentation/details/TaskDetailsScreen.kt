package com.example.myapplication.presentation.details

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.components.ConfirmDialog
import com.example.myapplication.presentation.components.ContentStateLayout
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

@Composable
fun TaskDetailsRoute(
    snackbar: SnackbarController,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onStartTimer: (String) -> Unit,
    viewModel: TaskDetailsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isDeleteDialogOpen by rememberSaveable { mutableStateOf(false) }
    val task = (state.content as? ContentState.Content)?.data

    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    LaunchedEffect(state.isDeleted) { if (state.isDeleted) onBack() }

    FocusScaffold(
        title = stringResource(R.string.details_title),
        snackbar = snackbar,
        onBack = onBack,
        actions = {
            if (task != null) {
                IconButton(onClick = { onEdit(task.id) }) {
                    Icon(painterResource(R.drawable.ic_edit), stringResource(R.string.action_edit))
                }
                IconButton(onClick = { isDeleteDialogOpen = true }) {
                    Icon(painterResource(R.drawable.ic_delete), stringResource(R.string.action_delete))
                }
            }
        },
    ) {
        ContentStateLayout(state = state.content, onRetry = viewModel::onRetry) {
            TaskDetails(it, onToggle = { viewModel.onToggle(it) }, onStart = { onStartTimer(it.id) })
        }
    }

    if (isDeleteDialogOpen && task != null) {
        ConfirmDialog(
            title = stringResource(R.string.delete_title),
            text = stringResource(R.string.delete_text, task.title),
            confirmText = stringResource(R.string.action_delete),
            onConfirm = {
                isDeleteDialogOpen = false
                viewModel.onDelete()
            },
            onDismiss = { isDeleteDialogOpen = false },
        )
    }
}

@Composable
private fun TaskDetails(task: FocusTask, onToggle: () -> Unit, onStart: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(task.title, style = MaterialTheme.typography.headlineMedium)
        Card(Modifier.fillMaxWidth().animateContentSize()) {
            Column(Modifier.padding(Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                InfoRow(
                    R.drawable.ic_check_circle,
                    stringResource(if (task.isCompleted) R.string.details_done else R.string.details_todo),
                )
                InfoRow(R.drawable.ic_timer, stringResource(R.string.details_planned, task.plannedMinutes))
                InfoRow(R.drawable.ic_schedule, stringResource(R.string.details_focused, task.focusedSeconds / 60))
                if (task.note.isNotEmpty()) InfoRow(R.drawable.ic_note, task.note)
            }
        }
        if (!task.isCompleted) {
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.details_start))
            }
        }
        OutlinedButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (task.isCompleted) R.string.details_reopen else R.string.details_complete))
        }
    }
}

@Composable
private fun InfoRow(@DrawableRes iconRes: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}
