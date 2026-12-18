package com.example.myapplication.domain.model

data class FocusTask(
    val id: String,
    val title: String,
    val note: String = "",
    val plannedMinutes: Int,
    val isCompleted: Boolean = false,
    val focusedSeconds: Int = 0,
    val createdAtMillis: Long,
)

data class TaskStats(
    val completed: Int,
    val remaining: Int,
    val focusMinutes: Int,
)

fun List<FocusTask>.toStats() = TaskStats(
    completed = count { it.isCompleted },
    remaining = count { !it.isCompleted },
    focusMinutes = sumOf { it.focusedSeconds } / 60,
)

data class Quote(val id: Int, val text: String, val author: String)

data class User(val id: String, val email: String)
