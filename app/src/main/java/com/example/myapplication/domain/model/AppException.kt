package com.example.myapplication.domain.model

/**
 * Every failure the app knows how to explain to the user.
 * The data layer converts Firebase, Retrofit and Room exceptions into these types,
 * so the domain and presentation layers never see a library exception.
 */
sealed class AppException(cause: Throwable? = null) : Exception(cause) {
    class NoConnection(cause: Throwable? = null) : AppException(cause)
    class WrongCredentials(cause: Throwable? = null) : AppException(cause)
    class EmailAlreadyUsed(cause: Throwable? = null) : AppException(cause)
    class WeakPassword(cause: Throwable? = null) : AppException(cause)
    class AccessDenied(cause: Throwable? = null) : AppException(cause)
    class SessionExpired : AppException()
    class NotFound : AppException()
    class Unknown(cause: Throwable? = null) : AppException(cause)
}
