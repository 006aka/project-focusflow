package com.example.myapplication.domain

import com.example.myapplication.domain.model.AppSettings
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.model.SyncStatus
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.domain.model.User
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.service.AnalyticsTracker
import com.example.myapplication.domain.service.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

fun task(
    id: String = "1",
    title: String = "Task",
    minutes: Int = 25,
    isCompleted: Boolean = false,
    focusedSeconds: Int = 0,
    createdAt: Long = 0,
) = FocusTask(id, title, "", minutes, isCompleted, focusedSeconds, createdAt)

class FakeTaskRepository(vararg initial: FocusTask) : TaskRepository {
    val tasks = MutableStateFlow(initial.toList())
    val clearedUsers = mutableListOf<String>()

    override fun observeTasks(): Flow<List<FocusTask>> = tasks
    override fun observeTask(id: String): Flow<FocusTask?> = tasks.map { list -> list.find { it.id == id } }
    override fun syncTasks(): Flow<SyncStatus> = flowOf(SyncStatus.UpToDate)
    override suspend fun saveTask(task: FocusTask) =
        tasks.update { list -> list.filterNot { it.id == task.id } + task }
    override suspend fun deleteTask(id: String) = tasks.update { list -> list.filterNot { it.id == id } }
    override suspend fun clearLocalTasks(userId: String) {
        clearedUsers += userId
    }
}

class FakeSettingsRepository(order: SortOrder) : SettingsRepository {
    private val settings = MutableStateFlow(AppSettings(sortOrder = order))
    override fun observeSettings(): Flow<AppSettings> = settings
    override suspend fun setThemeMode(mode: ThemeMode) = settings.update { it.copy(themeMode = mode) }
    override suspend fun setSortOrder(order: SortOrder) = settings.update { it.copy(sortOrder = order) }
}

class FakeAuthRepository : AuthRepository {
    val calls = mutableListOf<String>()
    override var currentUser: User? = User("uid", "a@b.kz")
    override fun observeUser(): Flow<User?> = flowOf(currentUser)
    override suspend fun signIn(email: String, password: String) {
        calls += "signIn $email"
    }
    override suspend fun signUp(email: String, password: String) {
        calls += "signUp $email"
    }
    override fun signOut() {
        currentUser = null
    }
}

class FakeAnalytics : AnalyticsTracker {
    val events = mutableListOf<String>()
    override fun screenViewed(name: String) = Unit
    override fun taskCreated(plannedMinutes: Int) {
        events += "created $plannedMinutes"
    }
    override fun sessionCompleted(focusedSeconds: Int) {
        events += "completed $focusedSeconds"
    }
}

class FakeClock(private val now: Long = 1_000L) : Clock {
    override fun nowMillis() = now
    override fun elapsedMillis() = now
}
