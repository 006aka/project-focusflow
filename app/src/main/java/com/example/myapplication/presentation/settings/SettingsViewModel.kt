package com.example.myapplication.presentation.settings

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.service.SessionReminder
import com.example.myapplication.domain.usecase.SignOutUseCase
import com.example.myapplication.presentation.common.STOP_TIMEOUT_MILLIS
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class SettingsUiState(
    val email: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val isSigningOut: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

class SettingsViewModel(
    authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
    private val signOut: SignOutUseCase,
    private val reminder: SessionReminder,
) : ViewModel() {

    private val isSigningOut = MutableStateFlow(false)
    private val messageRes = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        authRepository.observeUser(),
        settingsRepository.observeSettings(),
        isSigningOut,
        messageRes,
    ) { user, settings, isSigningOut, messageRes ->
        SettingsUiState(user?.email.orEmpty(), settings.themeMode, isSigningOut, messageRes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

    fun onThemeChange(mode: ThemeMode) {
        launchCatching(onError = { messageRes.value = it.messageRes }) { settingsRepository.setThemeMode(mode) }
    }

    fun onTestNotification() = reminder.showTest()

    fun onSignOut() {
        if (isSigningOut.value) return
        isSigningOut.value = true
        launchCatching(
            onError = {
                isSigningOut.value = false
                messageRes.value = it.messageRes
            },
        ) { signOut() }
    }

    fun onMessageShown() {
        messageRes.value = null
    }
}
