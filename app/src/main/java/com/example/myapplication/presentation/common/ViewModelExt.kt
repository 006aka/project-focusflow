package com.example.myapplication.presentation.common

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.domain.model.AppException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

const val STOP_TIMEOUT_MILLIS = 5_000L

/** Starts a coroutine in viewModelScope and reports an expected failure to [onError]. */
fun ViewModel.launchCatching(
    onError: (AppException) -> Unit,
    block: suspend () -> Unit,
): Job = viewModelScope.launch {
    try {
        block()
    } catch (e: AppException) {
        onError(e)
    }
}
