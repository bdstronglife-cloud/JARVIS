package com.example.data

import kotlinx.coroutines.flow.Flow

class MemoryRepository(private val memoryDao: MemoryDao) {
    val allItems: Flow<List<MemoryItem>> = memoryDao.getAllMemoryItems()

    fun getItemsByType(type: String): Flow<List<MemoryItem>> = memoryDao.getMemoryItemsByType(type)

    suspend fun insert(item: MemoryItem) {
        memoryDao.insertMemoryItem(item)
    }

    suspend fun update(item: MemoryItem) {
        memoryDao.updateMemoryItem(item)
    }

    suspend fun deleteById(id: Int) {
        memoryDao.deleteMemoryItemById(id)
    }

    suspend fun clear() {
        memoryDao.clearAll()
    }
}
