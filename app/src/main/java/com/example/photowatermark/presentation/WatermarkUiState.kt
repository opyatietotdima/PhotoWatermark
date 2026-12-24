package com.example.photowatermark.presentation

import com.example.photowatermark.domain.SavePhotoResult
import java.io.File

/**
 * Состояния UI процесса создания снимка с водяным знаком.
 */
sealed interface WatermarkUiState {
    data object Idle : WatermarkUiState

    /**
     * Снимок сделан, ожидает ввода кастомного текста (если чек-бокс текста активен).
     */
    data class CustomTextInputNeeded(
        val tempPhotoFile: File,
        val latitude: Double,
        val longitude: Double,
        val accuracy: Float? = null
    ) : WatermarkUiState

    data object Processing : WatermarkUiState

    /**
     * Фото сохранено одновременно в системную Галерею и во внутреннюю память.
     */
    data class Success(val result: SavePhotoResult) : WatermarkUiState

    data class Error(val message: String) : WatermarkUiState
}
