package com.example.myapplication.domain.repository

import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SyncStatus
import kotlinx.coroutines.flow.Flow

interface TaskRepository {
    /** Tasks of the signed-in user from the local database. Works offline. */
    fun observeTasks(): Flow<List<FocusTask>>

    /** One task, or null when it does not exist (any more). */
    fun observeTask(id: String): Flow<FocusTask?>

    /** Copies cloud changes into the local database for as long as the flow is collected. */
    fun syncTasks(): Flow<SyncStatus>

    /** Creates the task or overwrites the one with the same id. */
    suspend fun saveTask(task: FocusTask)
    suspend fun deleteTask(id: String)
    suspend fun clearLocalTasks(userId: String)
}
