package com.example.photowatermark.domain

/**
 * Репозиторий для сохранения и получения истории кастомного текста.
 */
interface TextHistoryRepository {
    /**
     * Возвращает список сохраненных вариантов текста (максимум 5, последние — первыми).
     */
    suspend fun getRecentTexts(): List<String>

    /**
     * Сохраняет введенный текст с перемещением его на 1-ю позицию без дубликатов.
     */
    suspend fun saveText(text: String)
}
