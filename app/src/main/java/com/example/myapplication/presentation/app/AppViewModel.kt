package com.example.myapplication.presentation.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.domain.repository.AuthRepository
import com.example.myapplication.domain.repository.PushRepository
import com.example.myapplication.domain.repository.SettingsRepository
import com.example.myapplication.domain.service.AnalyticsTracker
import com.example.myapplication.presentation.common.launchCatching
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppUiState(
    val isLoading: Boolean = true,
    val isSignedIn: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

/** State shared by the whole app: the session and the theme. */
class AppViewModel(
    authRepository: AuthRepository,
    settingsRepository: SettingsRepository,
    private val pushRepository: PushRepository,
    private val analytics: AnalyticsTracker,
) : ViewModel() {

    val uiState: StateFlow<AppUiState> =
        combine(authRepository.observeUser(), settingsRepository.observeSettings()) { user, settings ->
            AppUiState(isLoading = false, isSignedIn = user != null, themeMode = settings.themeMode)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            authRepository.observeUser().map { it?.id }.distinctUntilChanged().collect { userId ->
                if (userId != null) registerPushToken()
            }
        }
    }

    fun onScreenViewed(name: String) = analytics.screenViewed(name)

    private fun registerPushToken() {
        // Push messages are optional: without Google Play services or network the app still works.
        launchCatching(onError = {}) { pushRepository.registerToken() }
    }
}
