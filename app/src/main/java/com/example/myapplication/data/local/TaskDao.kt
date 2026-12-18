package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE userId = :userId")
    fun observeAll(userId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE userId = :userId AND id = :id")
    fun observeById(userId: String, id: String): Flow<TaskEntity?>

    @Upsert
    suspend fun upsert(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE userId = :userId AND id = :id")
    suspend fun deleteById(userId: String, id: String)

    @Query("DELETE FROM tasks WHERE userId = :userId")
    suspend fun deleteAll(userId: String)

    @Transaction
    suspend fun replaceAll(userId: String, tasks: List<TaskEntity>) {
        deleteAll(userId)
        upsert(tasks)
    }
}
