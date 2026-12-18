package com.example.myapplication.presentation.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.domain.usecase.MinutesError
import com.example.myapplication.domain.usecase.TaskInput
import com.example.myapplication.domain.usecase.TitleError
import com.example.myapplication.presentation.components.ContentStateLayout
import com.example.myapplication.presentation.components.FocusScaffold
import com.example.myapplication.presentation.components.FocusTextField
import com.example.myapplication.presentation.components.MessageEffect
import com.example.myapplication.presentation.components.SnackbarController
import com.example.myapplication.presentation.theme.Spacing
import org.koin.androidx.compose.koinViewModel

private const val NOTE_LINES = 3

@Composable
fun EditTaskRoute(
    snackbar: SnackbarController,
    onBack: () -> Unit,
    viewModel: EditTaskViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    MessageEffect(state.messageRes, snackbar, viewModel::onMessageShown)
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }

    FocusScaffold(
        title = stringResource(if (state.isNew) R.string.edit_title_new else R.string.edit_title_existing),
        snackbar = snackbar,
        onBack = onBack,
    ) {
        ContentStateLayout(state = state.content, onRetry = viewModel::onRetry) { input ->
            TaskForm(
                input = input,
                state = state,
                onTitleChange = viewModel::onTitleChange,
                onMinutesChange = viewModel::onMinutesChange,
                onNoteChange = viewModel::onNoteChange,
                onSave = viewModel::onSave,
            )
        }
    }
}

@Composable
private fun TaskForm(
    input: TaskInput,
    state: EditTaskUiState,
    onTitleChange: (String) -> Unit,
    onMinutesChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        FocusTextField(
            value = input.title,
            onValueChange = onTitleChange,
            labelRes = R.string.edit_field_title,
            errorRes = when (state.titleError) {
                TitleError.EMPTY -> R.string.error_title_empty
                TitleError.TOO_LONG -> R.string.error_title_long
                null -> null
            },
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
        )
        FocusTextField(
            value = input.minutes,
            onValueChange = onMinutesChange,
            labelRes = R.string.edit_field_minutes,
            errorRes = when (state.minutesError) {
                MinutesError.NOT_A_NUMBER -> R.string.error_minutes_number
                MinutesError.OUT_OF_RANGE -> R.string.error_minutes_range
                null -> null
            },
            enabled = !state.isSaving,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
        )
        FocusTextField(
            value = input.note,
            onValueChange = onNoteChange,
            labelRes = R.string.edit_field_note,
            enabled = !state.isSaving,
            singleLine = false,
            minLines = NOTE_LINES,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(if (state.isSaving) R.string.saving else R.string.action_save))
        }
    }
}
