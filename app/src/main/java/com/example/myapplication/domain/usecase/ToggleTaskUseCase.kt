package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.repository.TaskRepository

/** Marks a task as done or returns it to the list. Focus time already earned is kept. */
class ToggleTaskUseCase(private val taskRepository: TaskRepository) {
    suspend operator fun invoke(task: FocusTask) =
        taskRepository.saveTask(task.copy(isCompleted = !task.isCompleted))
}
