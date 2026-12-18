package com.example.myapplication.presentation.common

import androidx.annotation.StringRes

/** The four states every data screen can be in. */
sealed interface ContentState<out T> {
    data object Loading : ContentState<Nothing>
    data object Empty : ContentState<Nothing>
    data class Error(@StringRes val messageRes: Int) : ContentState<Nothing>
    data class Content<T>(val data: T) : ContentState<T>
}
