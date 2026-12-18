package com.example.myapplication.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.myapplication.data.common.appCall
import com.example.myapplication.domain.model.AppSettings
import com.example.myapplication.domain.model.SortOrder
import com.example.myapplication.domain.model.ThemeMode
import com.example.myapplication.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

class SettingsRepositoryImpl(private val dataStore: DataStore<Preferences>) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { preferences ->
            AppSettings(
                themeMode = enumByName(preferences[THEME_MODE], ThemeMode.SYSTEM),
                sortOrder = enumByName(preferences[SORT_ORDER], SortOrder.NEWEST),
            )
        }

    override suspend fun setThemeMode(mode: ThemeMode) = save(THEME_MODE, mode.name)

    override suspend fun setSortOrder(order: SortOrder) = save(SORT_ORDER, order.name)

    private suspend fun save(key: Preferences.Key<String>, value: String) {
        appCall { dataStore.edit { it[key] = value } }
    }

    private inline fun <reified T : Enum<T>> enumByName(name: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: default

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_ORDER = stringPreferencesKey("sort_order")
    }
}
