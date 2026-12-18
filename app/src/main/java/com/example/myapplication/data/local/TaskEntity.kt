package com.example.myapplication.data.local

import androidx.room.Entity

@Entity(tableName = "tasks", primaryKeys = ["userId", "id"])
data class TaskEntity(
    val userId: String,
    val id: String,
    val title: String,
    val note: String,
    val plannedMinutes: Int,
    val isCompleted: Boolean,
    val focusedSeconds: Int,
    val createdAtMillis: Long,
)
