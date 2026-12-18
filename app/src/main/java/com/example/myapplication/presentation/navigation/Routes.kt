package com.example.myapplication.presentation.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.myapplication.R

object Routes {
    const val ARG_TASK_ID = "taskId"

    const val AUTH = "auth"
    const val TASKS = "tasks"
    const val QUOTES = "quotes"
    const val SETTINGS = "settings"
    const val TASK_DETAILS = "task/{$ARG_TASK_ID}"
    const val TIMER = "timer/{$ARG_TASK_ID}"
    const val EDIT_TASK = "edit?$ARG_TASK_ID={$ARG_TASK_ID}"

    fun taskDetails(taskId: String) = "task/$taskId"
    fun timer(taskId: String) = "timer/$taskId"

    /** Without an id the form creates a new task. */
    fun editTask(taskId: String? = null) =
        if (taskId == null) "edit" else "edit?$ARG_TASK_ID=$taskId"
}

/** Destinations of the bottom bar. */
enum class TopLevelDestination(
    val route: String,
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
) {
    TASKS(Routes.TASKS, R.drawable.ic_checklist, R.string.nav_tasks),
    QUOTES(Routes.QUOTES, R.drawable.ic_quote, R.string.nav_quotes),
    SETTINGS(Routes.SETTINGS, R.drawable.ic_settings, R.string.nav_settings),
}
