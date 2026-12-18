package com.example.myapplication.presentation.edit

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.myapplication.R
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.usecase.MinutesError
import com.example.myapplication.domain.usecase.SaveTaskResult
import com.example.myapplication.domain.usecase.SaveTaskUseCase
import com.example.myapplication.domain.usecase.TaskInput
import com.example.myapplication.domain.usecase.TitleError
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import com.example.myapplication.presentation.navigation.Routes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

data class EditTaskUiState(
    val isNew: Boolean = true,
    val content: ContentState<TaskInput> = ContentState.Loading,
    val titleError: TitleError? = null,
    val minutesError: MinutesError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

/** The form is kept in SavedStateHandle, so typed text survives even when Android kills the process. */
class EditTaskViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val saveTask: SaveTaskUseCase,
) : ViewModel() {

    private val taskId: String? = savedStateHandle[Routes.ARG_TASK_ID]

    private val _uiState = MutableStateFlow(EditTaskUiState(isNew = taskId == null))
    val uiState: StateFlow<EditTaskUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun onRetry() = load()

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(titleError = null) }
        changeInput { it.copy(title = value) }
    }

    fun onNoteChange(value: String) = changeInput { it.copy(note = value.take(MAX_NOTE_LENGTH)) }

    fun onMinutesChange(value: String) {
        _uiState.update { it.copy(minutesError = null) }
        changeInput { it.copy(minutes = value) }
    }

    fun onSave() {
        val input = (_uiState.value.content as? ContentState.Content)?.data ?: return
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        launchCatching(
            onError = { error -> _uiState.update { it.copy(isSaving = false, messageRes = error.messageRes) } },
        ) {
            when (val result = saveTask(taskId, input)) {
                SaveTaskResult.Saved -> _uiState.update {
                    it.copy(isSaving = false, isSaved = true, messageRes = R.string.message_task_saved)
                }
                is SaveTaskResult.Invalid -> _uiState.update {
                    it.copy(isSaving = false, titleError = result.title, minutesError = result.minutes)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(messageRes = null) }

    private fun load() {
        _uiState.update { it.copy(content = ContentState.Loading) }
        launchCatching(
            onError = { error -> _uiState.update { it.copy(content = ContentState.Error(error.messageRes)) } },
        ) {
            showInput(savedInput() ?: initialInput())
        }
    }

    private suspend fun initialInput(): TaskInput {
        if (taskId == null) return TaskInput(title = "", note = "", minutes = DEFAULT_MINUTES)
        val task = taskRepository.observeTask(taskId).first() ?: throw AppException.NotFound()
        return TaskInput(title = task.title, note = task.note, minutes = task.plannedMinutes.toString())
    }

    private fun savedInput(): TaskInput? {
        val title: String = savedStateHandle[KEY_TITLE] ?: return null
        return TaskInput(
            title = title,
            note = savedStateHandle.get<String>(KEY_NOTE).orEmpty(),
            minutes = savedStateHandle.get<String>(KEY_MINUTES).orEmpty(),
        )
    }

    private fun changeInput(change: (TaskInput) -> TaskInput) {
        val current = (_uiState.value.content as? ContentState.Content)?.data ?: return
        showInput(change(current))
    }

    private fun showInput(input: TaskInput) {
        savedStateHandle[KEY_TITLE] = input.title
        savedStateHandle[KEY_NOTE] = input.note
        savedStateHandle[KEY_MINUTES] = input.minutes
        _uiState.update { it.copy(content = ContentState.Content(input)) }
    }

    private companion object {
        const val DEFAULT_MINUTES = "25"
        const val MAX_NOTE_LENGTH = 500
        const val KEY_TITLE = "form_title"
        const val KEY_NOTE = "form_note"
        const val KEY_MINUTES = "form_minutes"
    }
}
