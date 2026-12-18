package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.service.AnalyticsTracker
import kotlinx.coroutines.flow.first

/** Completes the task and adds the session to the focus time collected earlier. */
class FinishSessionUseCase(
    private val taskRepository: TaskRepository,
    private val analytics: AnalyticsTracker,
) {
    suspend operator fun invoke(taskId: String, focusedSeconds: Int) {
        val task = taskRepository.observeTask(taskId).first() ?: throw AppException.NotFound()
        taskRepository.saveTask(
            task.copy(isCompleted = true, focusedSeconds = task.focusedSeconds + focusedSeconds),
        )
        analytics.sessionCompleted(focusedSeconds)
    }
}
