package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_items ORDER BY timestamp DESC")
    fun getAllMemoryItems(): Flow<List<MemoryItem>>

    @Query("SELECT * FROM memory_items WHERE type = :type ORDER BY timestamp DESC")
    fun getMemoryItemsByType(type: String): Flow<List<MemoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemoryItem(item: MemoryItem)

    @Update
    suspend fun updateMemoryItem(item: MemoryItem)

    @Query("DELETE FROM memory_items WHERE id = :id")
    suspend fun deleteMemoryItemById(id: Int)

    @Query("DELETE FROM memory_items")
    suspend fun clearAll()
}
