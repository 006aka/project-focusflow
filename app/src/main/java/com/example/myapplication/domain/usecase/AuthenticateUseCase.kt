package com.example.myapplication.domain.usecase

import com.example.myapplication.domain.repository.AuthRepository

enum class AuthMode { SIGN_IN, SIGN_UP }

enum class EmailError { INVALID }

enum class PasswordError { EMPTY, TOO_SHORT }

sealed interface AuthResult {
    data object Success : AuthResult
    data class Invalid(val email: EmailError?, val password: PasswordError?) : AuthResult
}

/** Checks the credentials locally and only then contacts the server. */
class AuthenticateUseCase(private val authRepository: AuthRepository) {

    suspend operator fun invoke(email: String, password: String, mode: AuthMode): AuthResult {
        val cleanEmail = email.trim()
        val emailError = EmailError.INVALID.takeUnless { EMAIL_PATTERN.matches(cleanEmail) }
        val passwordError = when {
            password.isBlank() -> PasswordError.EMPTY
            mode == AuthMode.SIGN_UP && password.length < MIN_PASSWORD_LENGTH -> PasswordError.TOO_SHORT
            else -> null
        }
        if (emailError != null || passwordError != null) {
            return AuthResult.Invalid(emailError, passwordError)
        }
        when (mode) {
            AuthMode.SIGN_IN -> authRepository.signIn(cleanEmail, password)
            AuthMode.SIGN_UP -> authRepository.signUp(cleanEmail, password)
        }
        return AuthResult.Success
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
        val EMAIL_PATTERN = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s.]+")
    }
}
