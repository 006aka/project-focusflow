package com.example.myapplication.presentation.common

import androidx.annotation.StringRes
import com.example.myapplication.R
import com.example.myapplication.domain.model.AppException

@get:StringRes
val AppException.messageRes: Int
    get() = when (this) {
        is AppException.NoConnection -> R.string.error_no_connection
        is AppException.WrongCredentials -> R.string.error_wrong_credentials
        is AppException.EmailAlreadyUsed -> R.string.error_email_used
        is AppException.WeakPassword -> R.string.error_password_short
        is AppException.AccessDenied -> R.string.error_access_denied
        is AppException.SessionExpired -> R.string.error_session_expired
        is AppException.NotFound -> R.string.error_task_not_found
        is AppException.Unknown -> R.string.error_unknown
    }
