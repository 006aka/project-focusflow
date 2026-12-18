package com.example.myapplication.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quotes ORDER BY id")
    fun observeAll(): Flow<List<QuoteEntity>>

    @Upsert
    suspend fun upsert(quotes: List<QuoteEntity>)

    @Query("DELETE FROM quotes")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(quotes: List<QuoteEntity>) {
        deleteAll()
        upsert(quotes)
    }
}
