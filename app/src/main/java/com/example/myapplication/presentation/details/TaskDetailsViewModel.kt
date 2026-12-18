package com.example.myapplication.presentation.details

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.usecase.ToggleTaskUseCase
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.common.STOP_TIMEOUT_MILLIS
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import com.example.myapplication.presentation.navigation.Routes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class TaskDetailsUiState(
    val content: ContentState<FocusTask> = ContentState.Loading,
    val isDeleted: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TaskDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val toggleTask: ToggleTaskUseCase,
) : ViewModel() {

    private data class Action(
        val isDeleting: Boolean = false,
        val isDeleted: Boolean = false,
        @StringRes val messageRes: Int? = null,
    )

    private val taskId: String = savedStateHandle.get<String>(Routes.ARG_TASK_ID).orEmpty()
    private val loadAttempt = MutableStateFlow(0)
    private val action = MutableStateFlow(Action())

    val uiState: StateFlow<TaskDetailsUiState> = combine(
        loadAttempt.flatMapLatest { taskRepository.observeTask(taskId) },
        action,
    ) { task, action ->
        TaskDetailsUiState(
            content = when {
                action.isDeleting || action.isDeleted -> ContentState.Loading
                task == null -> ContentState.Error(R.string.error_task_not_found)
                else -> ContentState.Content(task)
            },
            isDeleted = action.isDeleted,
            messageRes = action.messageRes,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TaskDetailsUiState())

    fun onRetry() = loadAttempt.update { it + 1 }

    fun onToggle(task: FocusTask) {
        launchCatching(onError = { error -> action.update { it.copy(messageRes = error.messageRes) } }) {
            toggleTask(task)
        }
    }

    fun onDelete() {
        if (action.value.isDeleting) return
        action.update { it.copy(isDeleting = true) }
        launchCatching(onError = { error -> action.value = Action(messageRes = error.messageRes) }) {
            taskRepository.deleteTask(taskId)
            action.value = Action(isDeleted = true, messageRes = R.string.message_task_deleted)
        }
    }

    fun onMessageShown() = action.update { it.copy(messageRes = null) }
}
