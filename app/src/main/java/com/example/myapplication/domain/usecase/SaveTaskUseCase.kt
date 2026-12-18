package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.service.AnalyticsTracker
import com.example.myapplication.domain.service.Clock
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Raw text from the form. */
data class TaskInput(val title: String, val note: String, val minutes: String)

enum class TitleError { EMPTY, TOO_LONG }

enum class MinutesError { NOT_A_NUMBER, OUT_OF_RANGE }

sealed interface SaveTaskResult {
    data object Saved : SaveTaskResult
    data class Invalid(val title: TitleError?, val minutes: MinutesError?) : SaveTaskResult
}

/** Validates the form, then creates a task (taskId == null) or updates the existing one. */
class SaveTaskUseCase(
    private val taskRepository: TaskRepository,
    private val analytics: AnalyticsTracker,
    private val clock: Clock,
) {
    suspend operator fun invoke(taskId: String?, input: TaskInput): SaveTaskResult {
        val title = input.title.trim()
        val minutes = input.minutes.trim().toIntOrNull()
        val titleError = when {
            title.isEmpty() -> TitleError.EMPTY
            title.length > MAX_TITLE_LENGTH -> TitleError.TOO_LONG
            else -> null
        }
        val minutesError = when (minutes) {
            null -> MinutesError.NOT_A_NUMBER
            !in MIN_MINUTES..MAX_MINUTES -> MinutesError.OUT_OF_RANGE
            else -> null
        }
        if (titleError != null || minutes == null || minutesError != null) {
            return SaveTaskResult.Invalid(titleError, minutesError)
        }

        if (taskId == null) {
            create(title, input.note.trim(), minutes)
        } else {
            val existing = taskRepository.observeTask(taskId).first() ?: throw AppException.NotFound()
            taskRepository.saveTask(
                existing.copy(title = title, note = input.note.trim(), plannedMinutes = minutes),
            )
        }
        return SaveTaskResult.Saved
    }

    private suspend fun create(title: String, note: String, minutes: Int) {
        taskRepository.saveTask(
            FocusTask(
                id = UUID.randomUUID().toString(),
                title = title,
                note = note,
                plannedMinutes = minutes,
                createdAtMillis = clock.nowMillis(),
            ),
        )
        analytics.taskCreated(minutes)
    }

    companion object {
        const val MAX_TITLE_LENGTH = 120
        const val MIN_MINUTES = 1
        const val MAX_MINUTES = 180
    }
}
