package com.example.photowatermark.data

import android.content.Context
import com.example.photowatermark.domain.TextHistoryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Реализация хранения истории кастомного текста с использованием SharedPreferences.
 * Сохраняет до 5 элементов, предотвращает дублирование и упорядочивает по времени использования.
 */
class AndroidTextHistoryRepository(
    context: Context
) : TextHistoryRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override suspend fun getRecentTexts(): List<String> = withContext(Dispatchers.IO) {
        val rawData = prefs.getString(KEY_TEXT_HISTORY, null) ?: return@withContext emptyList()
        if (rawData.isBlank()) emptyList() else rawData.split(DELIMITER)
    }

    override suspend fun saveText(text: String): Unit = withContext(Dispatchers.IO) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return@withContext

        val currentList = getRecentTexts().toMutableList()
        // Удаляем дубликаты (без учета регистра)
        currentList.removeAll { it.equals(trimmed, ignoreCase = true) }
        // Добавляем на 1-ю позицию
        currentList.add(0, trimmed)

        val updatedList = currentList.take(MAX_HISTORY_ITEMS)
        val serialized = updatedList.joinToString(DELIMITER)

        prefs.edit().putString(KEY_TEXT_HISTORY, serialized).apply()
    }

    companion object {
        private const val PREFS_NAME = "watermark_text_history_prefs"
        private const val KEY_TEXT_HISTORY = "recent_custom_texts"
        private const val DELIMITER = "|||"
        private const val MAX_HISTORY_ITEMS = 5
    }
}
