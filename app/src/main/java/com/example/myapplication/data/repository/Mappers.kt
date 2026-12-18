package com.example.myapplication.data.repository

import com.google.firebase.Timestamp
import com.example.myapplication.data.local.QuoteEntity
import com.example.myapplication.data.local.TaskEntity
import com.example.myapplication.data.remote.QuoteDto
import com.example.myapplication.data.remote.RemoteTask
import com.example.myapplication.data.remote.TaskDto
import com.example.myapplication.domain.model.FocusTask
import com.example.myapplication.domain.model.Quote
import java.util.Date

fun TaskEntity.toDomain() = FocusTask(
    id = id,
    title = title,
    note = note,
    plannedMinutes = plannedMinutes,
    isCompleted = isCompleted,
    focusedSeconds = focusedSeconds,
    createdAtMillis = createdAtMillis,
)

fun FocusTask.toEntity(userId: String) = TaskEntity(
    userId = userId,
    id = id,
    title = title,
    note = note,
    plannedMinutes = plannedMinutes,
    isCompleted = isCompleted,
    focusedSeconds = focusedSeconds,
    createdAtMillis = createdAtMillis,
)

fun FocusTask.toDto() = TaskDto(
    title = title,
    note = note,
    plannedMinutes = plannedMinutes,
    completed = isCompleted,
    focusedSeconds = focusedSeconds,
    createdAt = Timestamp(Date(createdAtMillis)),
)

fun RemoteTask.toEntity(userId: String) = TaskEntity(
    userId = userId,
    id = id,
    title = data.title,
    note = data.note,
    plannedMinutes = data.plannedMinutes,
    isCompleted = data.completed,
    focusedSeconds = data.focusedSeconds,
    createdAtMillis = data.createdAt?.toDate()?.time ?: 0L,
)

/** Returns null for a broken record, so one bad quote does not break the whole list. */
fun QuoteDto.toEntityOrNull(): QuoteEntity? {
    val quoteText = text?.takeIf { it.isNotBlank() } ?: return null
    return QuoteEntity(id = id ?: return null, text = quoteText, author = author.orEmpty())
}

fun QuoteEntity.toDomain() = Quote(id = id, text = text, author = author)
