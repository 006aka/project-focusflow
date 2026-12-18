package com.example.myapplication.domain.repository

/** Stores the push token of this device in the profile of the signed-in user. */
interface PushRepository {
    suspend fun registerToken()
    suspend fun saveToken(token: String)
    suspend fun clearToken()
}
