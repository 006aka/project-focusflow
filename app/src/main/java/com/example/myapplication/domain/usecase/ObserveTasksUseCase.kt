package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** Tasks in the order the user has chosen. Unfinished tasks always come first. */
class ObserveTasksUseCase(
    private val taskRepository: TaskRepository,
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<List<FocusTask>> =
        combine(taskRepository.observeTasks(), settingsRepository.observeSettings()) { tasks, settings ->
            tasks.sortedWith(compareBy<FocusTask> { it.isCompleted }.then(settings.sortOrder.comparator()))
        }

    private fun SortOrder.comparator(): Comparator<FocusTask> = when (this) {
        SortOrder.NEWEST -> compareByDescending { it.createdAtMillis }
        SortOrder.TITLE -> compareBy { it.title.lowercase() }
        SortOrder.DURATION -> compareBy { it.plannedMinutes }
    }
}
