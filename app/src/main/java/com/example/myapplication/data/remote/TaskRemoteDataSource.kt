package com.example.myapplication.data.remote

import com.google.firebase.Timestamp
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/** Firestore document users/{uid}/focusTasks/{taskId}. Defaults let Firestore create it. */
data class TaskDto(
    val title: String = "",
    val note: String = "",
    val plannedMinutes: Int = 25,
    val completed: Boolean = false,
    val focusedSeconds: Int = 0,
    val createdAt: Timestamp? = null,
)

data class RemoteTask(val id: String, val data: TaskDto)

data class RemoteTasksSnapshot(val tasks: List<RemoteTask>, val isFromCache: Boolean)

class TaskRemoteDataSource(private val firestore: FirebaseFirestore) {

    /** INCLUDE also reports when the server confirms cached data, which tells us we are online. */
    fun observeTasks(userId: String): Flow<RemoteTasksSnapshot> =
        tasks(userId).snapshots(MetadataChanges.INCLUDE).map { snapshot ->
            RemoteTasksSnapshot(
                tasks = snapshot.documents.mapNotNull { document ->
                    document.toObject(TaskDto::class.java)?.let { RemoteTask(document.id, it) }
                },
                isFromCache = snapshot.metadata.isFromCache,
            )
        }

    suspend fun save(userId: String, taskId: String, task: TaskDto) = awaitServer {
        tasks(userId).document(taskId).set(task, SetOptions.merge()).await()
    }

    suspend fun delete(userId: String, taskId: String) = awaitServer {
        tasks(userId).document(taskId).delete().await()
    }

    /**
     * Firestore puts every write into its own offline queue at once, but await() returns only
     * after the server has answered. Offline that would never happen, so we stop waiting
     * after a short time; the write itself stays in the queue and is sent later.
     */
    private suspend fun awaitServer(write: suspend () -> Unit) {
        withTimeoutOrNull(SERVER_TIMEOUT_MILLIS) { write() }
    }

    private fun tasks(userId: String): CollectionReference =
        firestore.collection("users").document(userId).collection("focusTasks")

    private companion object {
        const val SERVER_TIMEOUT_MILLIS = 2_000L
    }
}
