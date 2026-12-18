package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.PushRepository
import com.example.myapplication.domain.repository.TaskRepository
import kotlinx.coroutines.withTimeoutOrNull

/** Leaves nothing of the old account on the device. */
class SignOutUseCase(
    private val authRepository: AuthRepository,
    private val pushRepository: PushRepository,
    private val taskRepository: TaskRepository,
) {
    suspend operator fun invoke() {
        val user = authRepository.currentUser ?: return
        try {
            withTimeoutOrNull(TOKEN_TIMEOUT_MILLIS) { pushRepository.clearToken() }
        } catch (_: AppException) {
            // Being offline must not stop the user from signing out.
        }
        authRepository.signOut()
        taskRepository.clearLocalTasks(user.id)
    }

    private companion object {
        const val TOKEN_TIMEOUT_MILLIS = 1_500L
    }
}
