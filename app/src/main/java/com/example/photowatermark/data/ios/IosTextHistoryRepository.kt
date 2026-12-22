package com.example.photowatermark.data.ios

import com.example.photowatermark.domain.TextHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Реализация хранения истории кастомных текстов на iOS с использованием NSUserDefaults / InMemory.
 */
class IosTextHistoryRepository : TextHistoryRepository {

    private val storage = mutableListOf<String>()

    override suspend fun getRecentTexts(): List<String> = withContext(Dispatchers.Default) {
        storage.toList()
    }

    override suspend fun saveText(text: String): Unit = withContext(Dispatchers.Default) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext

        storage.removeAll { it.equals(trimmed, ignoreCase = true) }
        storage.add(0, trimmed)

        if (storage.size > 5) {
            val sub = storage.take(5)
            storage.clear()
            storage.addAll(sub)
        }
    }
}
