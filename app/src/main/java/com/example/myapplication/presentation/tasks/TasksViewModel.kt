package com.example.myapplication.presentation.tasks

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.model.SyncStatus
import com.example.myapplication.domain.model.TaskStats
import com.example.myapplication.domain.model.toStats
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.usecase.ObserveTasksUseCase
import com.example.myapplication.domain.usecase.ToggleTaskUseCase
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.common.STOP_TIMEOUT_MILLIS
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

enum class TaskFilter { ALL, TODO, DONE }

data class TasksContent(
    val tasks: List<FocusTask>,
    val stats: TaskStats,
    val isOffline: Boolean,
)

data class TasksUiState(
    val content: ContentState<TasksContent> = ContentState.Loading,
    val filter: TaskFilter = TaskFilter.ALL,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    @StringRes val messageRes: Int? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModel(
    observeTasks: ObserveTasksUseCase,
    taskRepository: TaskRepository,
    private val settingsRepository: SettingsRepository,
    private val toggleTask: ToggleTaskUseCase,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val filter = savedStateHandle.getStateFlow(KEY_FILTER, TaskFilter.ALL)
    private val messageRes = MutableStateFlow<Int?>(null)
    private val syncAttempt = MutableStateFlow(0)

    private val content: Flow<ContentState<TasksContent>> = combine(
        observeTasks(),
        syncAttempt.flatMapLatest { taskRepository.syncTasks() },
        filter,
    ) { tasks, sync, filter -> contentOf(tasks, sync, filter) }

    val uiState: StateFlow<TasksUiState> = combine(
        content,
        filter,
        settingsRepository.observeSettings().map { it.sortOrder },
        messageRes,
        ::TasksUiState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TasksUiState())

    fun onRetry() = syncAttempt.update { it + 1 }

    fun onFilterChange(value: TaskFilter) {
        savedStateHandle[KEY_FILTER] = value
    }

    fun onSortOrderChange(value: SortOrder) {
        launchCatching(onError = { messageRes.value = it.messageRes }) {
            settingsRepository.setSortOrder(value)
        }
    }

    fun onToggle(task: FocusTask) {
        launchCatching(onError = { messageRes.value = it.messageRes }) { toggleTask(task) }
    }

    fun onMessageShown() {
        messageRes.value = null
    }

    /** Local data always wins: a failed sync hides the list only when there is nothing to show. */
    private fun contentOf(
        tasks: List<FocusTask>,
        sync: SyncStatus,
        filter: TaskFilter,
    ): ContentState<TasksContent> = when {
        tasks.isNotEmpty() -> ContentState.Content(
            TasksContent(
                tasks = tasks.filter { it.matches(filter) },
                stats = tasks.toStats(),
                isOffline = sync is SyncStatus.Offline || sync is SyncStatus.Failed,
            ),
        )
        sync is SyncStatus.Failed -> ContentState.Error(sync.error.messageRes)
        sync is SyncStatus.Offline -> ContentState.Error(R.string.error_no_connection)
        sync is SyncStatus.InProgress -> ContentState.Loading
        else -> ContentState.Empty
    }

    private fun FocusTask.matches(filter: TaskFilter) = when (filter) {
        TaskFilter.ALL -> true
        TaskFilter.TODO -> !isCompleted
        TaskFilter.DONE -> isCompleted
    }

    private companion object {
        const val KEY_FILTER = "filter"
    }
}
