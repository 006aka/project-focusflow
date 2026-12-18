package com.example.myapplication.domain.repository

import com.example.myapplication.domain.model.AppSettings
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setSortOrder(order: SortOrder)
}
