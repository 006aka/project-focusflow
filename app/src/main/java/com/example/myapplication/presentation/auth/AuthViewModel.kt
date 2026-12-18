package com.example.myapplication.presentation.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import com.example.myapplication.domain.usecase.AuthMode
import com.example.myapplication.domain.usecase.AuthResult
import com.example.myapplication.domain.usecase.AuthenticateUseCase
import com.example.myapplication.domain.usecase.EmailError
import com.example.myapplication.domain.usecase.PasswordError
import com.example.myapplication.presentation.common.launchCatching
import com.example.myapplication.presentation.common.messageRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val email: String = "",
    val password: String = "",
    val emailError: EmailError? = null,
    val passwordError: PasswordError? = null,
    val isLoading: Boolean = false,
    @StringRes val messageRes: Int? = null,
)

class AuthViewModel(private val authenticate: AuthenticateUseCase) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, emailError = null) }

    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null) }

    fun onSwitchMode() = _uiState.update {
        val newMode = if (it.mode == AuthMode.SIGN_IN) AuthMode.SIGN_UP else AuthMode.SIGN_IN
        it.copy(mode = newMode, emailError = null, passwordError = null)
    }

    /** On success nothing is done here: AppViewModel sees the new session and opens the task list. */
    fun onSubmit() {
        val form = _uiState.value
        if (form.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        launchCatching(
            onError = { error -> _uiState.update { it.copy(isLoading = false, messageRes = error.messageRes) } },
        ) {
            when (val result = authenticate(form.email, form.password, form.mode)) {
                AuthResult.Success -> _uiState.update { it.copy(isLoading = false, password = "") }
                is AuthResult.Invalid -> _uiState.update {
                    it.copy(isLoading = false, emailError = result.email, passwordError = result.password)
                }
            }
        }
    }

    fun onMessageShown() = _uiState.update { it.copy(messageRes = null) }
}
