package com.example.myapplication.presentation.timer

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.R
import com.example.myapplication.domain.model.AppException
import com.example.myapplication.domain.model.CountdownTimer
import com.example.myapplication.domain.model.Quote
import com.example.myapplication.domain.repository.QuoteRepository
import com.example.myapplication.domain.repository.TaskRepository
import com.example.myapplication.domain.service.Clock
import com.example.myapplication.domain.service.SessionReminder
import com.example.myapplication.domain.usecase.FinishSessionUseCase
import com.example.myapplication.presentation.common.ContentState
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import com.example.myapplication.presentation.navigation.Routes
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TimerContent(
    val taskTitle: String,
    val timer: CountdownTimer,
    /** A random quote from the cache. Null until quotes are downloaded for the first time. */
    val quote: Quote?,
)

data class TimerUiState(
    val content: ContentState<TimerContent> = ContentState.Loading,
    val isSaving: Boolean = false,
    val isFinished: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

class TimerViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val taskRepository: TaskRepository,
    private val quoteRepository: QuoteRepository,
    private val finishSession: FinishSessionUseCase,
    private val reminder: SessionReminder,
    private val clock: Clock,
) : ViewModel() {

    private val taskId: String = savedStateHandle.get<String>(Routes.ARG_TASK_ID).orEmpty()
    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var tickJob: Job? = null
    private val currentContent: TimerContent?
        get() = (_uiState.value.content as? ContentState.Content)?.data

    init {
        load()
    }

    fun onRetry() = load()

    fun onStart() {
        val content = currentContent ?: return
        val timer = content.timer.start(clock.elapsedMillis())
        if (!timer.isRunning) return
        showTimer(timer)
        reminder.schedule(content.taskTitle, timer.remainingMillis)
        startTicking()
    }

    fun onPause() {
        val content = currentContent ?: return
        stopTicking()
        showTimer(content.timer.pause(clock.elapsedMillis()))
    }

    fun onFinish() {
        if (_uiState.value.isSaving) return
        onPause()
        val focusedSeconds = currentContent?.timer?.elapsedSeconds ?: return
        _uiState.update { it.copy(isSaving = true) }
        launchCatching(
            onError = { error -> _uiState.update { it.copy(isSaving = false, messageRes = error.messageRes) } },
        ) {
            finishSession(taskId, focusedSeconds)
            _uiState.update { it.copy(isFinished = true, messageRes = R.string.message_session_saved) }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(messageRes = null) }

    /** The user left the screen, so the session is over and must not ring later. */
    override fun onCleared() {
        if (currentContent?.timer?.isRunning == true) reminder.cancel()
    }

    private fun load() {
        _uiState.update { it.copy(content = ContentState.Loading) }
        launchCatching(
            onError = { error -> _uiState.update { it.copy(content = ContentState.Error(error.messageRes)) } },
        ) {
            val task = taskRepository.observeTask(taskId).first() ?: throw AppException.NotFound()
            val timer = restoreTimer(totalSeconds = task.plannedMinutes * SECONDS_IN_MINUTE)
            val quote = quoteRepository.observeQuotes().first().randomOrNull()
            _uiState.update { it.copy(content = ContentState.Content(TimerContent(task.title, timer, quote))) }
            if (timer.isRunning) startTicking()
        }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = viewModelScope.launch {
            while (currentContent?.timer?.isRunning == true) {
                delay(TICK_MILLIS)
                currentContent?.let { showTimer(it.timer.tick(clock.elapsedMillis())) }
            }
        }
    }

    private fun stopTicking() {
        tickJob?.cancel()
        reminder.cancel()
    }

    private fun showTimer(timer: CountdownTimer) {
        savedStateHandle[KEY_REMAINING] = timer.remainingMillis
        savedStateHandle[KEY_ENDS_AT] = timer.endsAtMillis
        _uiState.update { state ->
            val content = state.content as? ContentState.Content ?: return@update state
            state.copy(content = ContentState.Content(content.data.copy(timer = timer)))
        }
    }

    /** Continues a session that was interrupted because Android killed the process. */
    private fun restoreTimer(totalSeconds: Int): CountdownTimer {
        val remaining: Long = savedStateHandle[KEY_REMAINING] ?: return CountdownTimer(totalSeconds)
        return CountdownTimer(totalSeconds, remaining, savedStateHandle[KEY_ENDS_AT])
            .tick(clock.elapsedMillis())
    }

    private companion object {
        const val SECONDS_IN_MINUTE = 60
        const val TICK_MILLIS = 250L
        const val KEY_REMAINING = "timer_remaining"
        const val KEY_ENDS_AT = "timer_ends_at"
    }
}
