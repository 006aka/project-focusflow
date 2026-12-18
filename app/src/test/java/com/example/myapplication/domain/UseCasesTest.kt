package com.example.myapplication.domain

import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.repository.PushRepository
import com.example.myapplication.domain.usecase.AuthMode
import com.example.myapplication.domain.usecase.AuthResult
import com.example.myapplication.domain.usecase.AuthenticateUseCase
import com.example.myapplication.domain.usecase.EmailError
import com.example.myapplication.domain.usecase.FinishSessionUseCase
import com.example.myapplication.domain.usecase.MinutesError
import com.example.myapplication.domain.usecase.ObserveTasksUseCase
import com.example.myapplication.domain.usecase.PasswordError
import com.example.myapplication.domain.usecase.SaveTaskResult
import com.example.myapplication.domain.usecase.SaveTaskUseCase
import com.example.myapplication.domain.usecase.SignOutUseCase
import com.example.myapplication.domain.usecase.TaskInput
import com.example.myapplication.domain.usecase.TitleError
import com.example.myapplication.domain.usecase.ToggleTaskUseCase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UseCasesTest {
    private val analytics = FakeAnalytics()

    @Test
    fun saveTaskReportsEveryWrongField() = runTest {
        val repository = FakeTaskRepository()
        val saveTask = SaveTaskUseCase(repository, analytics, FakeClock())

        assertEquals(
            SaveTaskResult.Invalid(TitleError.EMPTY, MinutesError.NOT_A_NUMBER),
            saveTask(null, TaskInput(title = "  ", note = "", minutes = "abc")),
        )
        assertEquals(
            SaveTaskResult.Invalid(TitleError.TOO_LONG, MinutesError.OUT_OF_RANGE),
            saveTask(null, TaskInput(title = "a".repeat(121), note = "", minutes = "181")),
        )
        assertTrue(repository.tasks.value.isEmpty())
    }

    @Test
    fun saveTaskCreatesATrimmedTask() = runTest {
        val repository = FakeTaskRepository()
        val result = SaveTaskUseCase(repository, analytics, FakeClock(now = 77))(
            null, TaskInput(title = " Read ", note = " ch. 1 ", minutes = "30"),
        )
        val saved = repository.tasks.value.single()
        assertEquals(SaveTaskResult.Saved, result)
        assertEquals(
            listOf("Read", "ch. 1", 30, 77L),
            listOf(saved.title, saved.note, saved.plannedMinutes, saved.createdAtMillis),
        )
        assertEquals(listOf("created 30"), analytics.events)
    }

    @Test
    fun editingKeepsProgress() = runTest {
        val repository = FakeTaskRepository(task(focusedSeconds = 90, createdAt = 5))
        SaveTaskUseCase(repository, analytics, FakeClock())("1", TaskInput("New", "", "10"))
        assertEquals(
            task(title = "New", minutes = 10, focusedSeconds = 90, createdAt = 5),
            repository.tasks.value.single(),
        )
        assertTrue(analytics.events.isEmpty())
    }

    @Test
    fun finishingASessionAddsFocusTime() = runTest {
        val repository = FakeTaskRepository(task(focusedSeconds = 60))
        FinishSessionUseCase(repository, analytics)("1", focusedSeconds = 30)
        assertEquals(task(isCompleted = true, focusedSeconds = 90), repository.tasks.value.single())
        assertEquals(listOf("completed 30"), analytics.events)
    }

    @Test
    fun finishingADeletedTaskFails() = runTest {
        val error = runCatching { FinishSessionUseCase(FakeTaskRepository(), analytics)("1", 30) }.exceptionOrNull()
        assertTrue(error is AppException.NotFound)
    }

    @Test
    fun toggleKeepsFocusTime() = runTest {
        val repository = FakeTaskRepository(task(isCompleted = true, focusedSeconds = 60))
        ToggleTaskUseCase(repository)(repository.tasks.value.single())
        assertEquals(task(isCompleted = false, focusedSeconds = 60), repository.tasks.value.single())
    }

    @Test
    fun tasksAreSortedByTheSettingWithDoneOnesLast() = runTest {
        val repository = FakeTaskRepository(
            task(id = "a", title = "beta", minutes = 50, createdAt = 1),
            task(id = "b", title = "Alpha", minutes = 60, createdAt = 2),
            task(id = "c", title = "Aaa", minutes = 1, createdAt = 3, isCompleted = true),
        )
        suspend fun idsFor(order: SortOrder) =
            ObserveTasksUseCase(repository, FakeSettingsRepository(order))().first().map { it.id }

        assertEquals(listOf("b", "a", "c"), idsFor(SortOrder.NEWEST))
        assertEquals(listOf("b", "a", "c"), idsFor(SortOrder.TITLE))
        assertEquals(listOf("a", "b", "c"), idsFor(SortOrder.DURATION))
    }

    @Test
    fun wrongCredentialsNeverReachTheServer() = runTest {
        val auth = FakeAuthRepository()
        val authenticate = AuthenticateUseCase(auth)
        assertEquals(
            AuthResult.Invalid(EmailError.INVALID, PasswordError.EMPTY),
            authenticate("student@", "", AuthMode.SIGN_IN),
        )
        assertEquals(
            AuthResult.Invalid(null, PasswordError.TOO_SHORT),
            authenticate("a@kbtu.kz", "12345", AuthMode.SIGN_UP),
        )
        assertTrue(auth.calls.isEmpty())
        assertEquals(AuthResult.Success, authenticate(" a@kbtu.kz ", "123456", AuthMode.SIGN_UP))
        assertEquals(listOf("signUp a@kbtu.kz"), auth.calls)
    }

    @Test
    fun signOutWorksOffline() = runTest {
        val auth = FakeAuthRepository()
        val tasks = FakeTaskRepository()
        val offlinePush = object : PushRepository {
            override suspend fun registerToken() = Unit
            override suspend fun saveToken(token: String) = Unit
            override suspend fun clearToken() = throw AppException.NoConnection()
        }
        SignOutUseCase(auth, offlinePush, tasks)()
        assertNull(auth.currentUser)
        assertEquals(listOf("uid"), tasks.clearedUsers)
    }
}
