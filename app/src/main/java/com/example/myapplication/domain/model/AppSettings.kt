package com.example.myapplication.domain.model

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class SortOrder { NEWEST, TITLE, DURATION }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val sortOrder: SortOrder = SortOrder.NEWEST,
)
