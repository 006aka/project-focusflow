package com.example.myapplication.data.repository

import com.example.myapplication.data.common.appCall
import com.example.myapplication.data.common.toAppException
import com.example.myapplication.data.local.TaskDao
import com.example.myapplication.data.remote.RemoteTasksSnapshot
import com.example.myapplication.data.remote.TaskRemoteDataSource
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SyncStatus
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.TaskRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext

/**
 * Offline-first repository. The UI reads only Room; Firestore is synchronised behind it.
 * A change goes to Room first (the screen updates at once) and then to Firestore.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TaskRepositoryImpl(
    private val authRepository: AuthRepository,
    private val taskDao: TaskDao,
    private val remote: TaskRemoteDataSource,
    private val ioDispatcher: CoroutineDispatcher,
) : TaskRepository {

    private val userId: Flow<String?> =
        authRepository.observeUser().map { it?.id }.distinctUntilChanged()

    override fun observeTasks(): Flow<List<FocusTask>> = userId.flatMapLatest { uid ->
        if (uid == null) {
            flowOf(emptyList())
        } else {
            taskDao.observeAll(uid).map { tasks -> tasks.map { it.toDomain() } }
        }
    }.distinctUntilChanged().flowOn(ioDispatcher)

    override fun observeTask(id: String): Flow<FocusTask?> = userId.flatMapLatest { uid ->
        if (uid == null) flowOf(null) else taskDao.observeById(uid, id).map { it?.toDomain() }
    }.distinctUntilChanged().flowOn(ioDispatcher)

    override fun syncTasks(): Flow<SyncStatus> = userId.flatMapLatest { uid ->
        if (uid == null) emptyFlow() else syncTasksOf(uid)
    }.flowOn(ioDispatcher)

    private fun syncTasksOf(uid: String): Flow<SyncStatus> =
        remote.observeTasks(uid)
            .onEach { snapshot -> storeSnapshot(uid, snapshot) }
            .transformLatest { snapshot ->
                if (snapshot.isFromCache) {
                    // Cached data also arrives first when we are online. Wait for the server a bit.
                    delay(OFFLINE_DELAY_MILLIS)
                    emit(SyncStatus.Offline)
                } else {
                    emit(SyncStatus.UpToDate)
                }
            }
            .onStart<SyncStatus> { emit(SyncStatus.InProgress) }
            .catch { emit(SyncStatus.Failed(it.toAppException())) }

    private suspend fun storeSnapshot(uid: String, snapshot: RemoteTasksSnapshot) {
        val tasks = snapshot.tasks.map { it.toEntity(uid) }
        // Only the server knows the complete list. A cached one may be partial, so it never deletes.
        if (snapshot.isFromCache) taskDao.upsert(tasks) else taskDao.replaceAll(uid, tasks)
    }

    override suspend fun saveTask(task: FocusTask) = write { uid ->
        taskDao.upsert(listOf(task.toEntity(uid)))
        remote.save(uid, task.id, task.toDto())
    }

    override suspend fun deleteTask(id: String) = write { uid ->
        taskDao.deleteById(uid, id)
        remote.delete(uid, id)
    }

    override suspend fun clearLocalTasks(userId: String) = withContext(ioDispatcher) {
        appCall { taskDao.deleteAll(userId) }
    }

    private suspend fun write(block: suspend (uid: String) -> Unit) = withContext(ioDispatcher) {
        appCall {
            val user = authRepository.currentUser ?: throw AppException.SessionExpired()
            block(user.id)
        }
    }

    private companion object {
        const val OFFLINE_DELAY_MILLIS = 2_000L
    }
}
