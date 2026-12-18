package com.example.myapplication.domain.model

/** State of the cloud synchronisation that runs behind the local task list. */
sealed interface SyncStatus {
    data object InProgress : SyncStatus
    data object UpToDate : SyncStatus
    data object Offline : SyncStatus
    data class Failed(val error: AppException) : SyncStatus
}
