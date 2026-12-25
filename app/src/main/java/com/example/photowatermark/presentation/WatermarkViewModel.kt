package com.example.photowatermark.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.photowatermark.domain.ProcessWatermarkPhotoUseCase
import com.example.photowatermark.domain.TextHistoryRepository
import com.example.photowatermark.domain.WatermarkPresets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/**
 * ViewModel для управления обработкой снимков с поддержкой фонового сохранения чистой версии.
 */
class WatermarkViewModel(
    private val processWatermarkPhotoUseCase: ProcessWatermarkPhotoUseCase,
    private val textHistoryRepository: TextHistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<WatermarkUiState>(WatermarkUiState.Idle)
    val uiState: StateFlow<WatermarkUiState> = _uiState.asStateFlow()

    private val _presets = MutableStateFlow(WatermarkPresets())
    val presets: StateFlow<WatermarkPresets> = _presets.asStateFlow()

    private val _recentTexts = MutableStateFlow<List<String>>(emptyList())
    val recentTexts: StateFlow<List<String>> = _recentTexts.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(false)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val _isFlashEnabled = MutableStateFlow(false)
    val isFlashEnabled: StateFlow<Boolean> = _isFlashEnabled.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    init {
        refreshRecentTexts()
    }

    fun refreshRecentTexts() {
        viewModelScope.launch {
            _recentTexts.value = textHistoryRepository.getRecentTexts()
        }
    }

    fun updatePresets(transform: (WatermarkPresets) -> WatermarkPresets) {
        _presets.update(transform)
    }

    fun setStampOffset(xFraction: Float, yFraction: Float) {
        _presets.update { it.copy(offsetXFraction = xFraction, offsetYFraction = yFraction) }
    }

    fun setCustomLogoFile(file: File?): Boolean {
        if (file != null && file.length() > 1024 * 1024) {
            _errorMessage.value = "Размер логотипа не должен превышать 1 МБ!"
            return false
        }
        _errorMessage.value = null
        _presets.update { it.copy(showLogo = true, customLogoFile = file) }
        return true
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun toggleCameraFacing() {
        _isFrontCamera.update { !it }
    }

    fun toggleFlash() {
        _isFlashEnabled.update { !it }
    }

    /**
     * Фоновое сохранение чистой версии с водяным знаком (без блокировки перехода в холст).
     */
    fun saveCleanWatermarkPhotoSilently(
        photoFile: File,
        latitude: Double,
        longitude: Double,
        accuracy: Float? = null
    ) {
        viewModelScope.launch {
            processWatermarkPhotoUseCase(
                photoFile = photoFile,
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy,
                presets = _presets.value
            )
        }
    }

    fun onPhotoCaptured(
        photoFile: File,
        latitude: Double,
        longitude: Double,
        accuracy: Float? = null
    ) {
        if (_presets.value.enableCustomText) {
            _uiState.value = WatermarkUiState.CustomTextInputNeeded(
                tempPhotoFile = photoFile,
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy
            )
        } else {
            processPhotoInternal(
                photoFile = photoFile,
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy,
                presets = _presets.value
            )
        }
    }

    fun confirmCustomTextAndProcess(
        photoFile: File,
        latitude: Double,
        longitude: Double,
        accuracy: Float? = null,
        customText: String
    ) {
        val updatedPresets = _presets.value.copy(
            customText = customText.ifBlank { null }
        )
        _presets.value = updatedPresets
        processPhotoInternal(
            photoFile = photoFile,
            latitude = latitude,
            longitude = longitude,
            accuracy = accuracy,
            presets = updatedPresets
        )
    }

    private fun processPhotoInternal(
        photoFile: File,
        latitude: Double,
        longitude: Double,
        accuracy: Float?,
        presets: WatermarkPresets
    ) {
        viewModelScope.launch {
            _uiState.value = WatermarkUiState.Processing
            val result = processWatermarkPhotoUseCase(
                photoFile = photoFile,
                latitude = latitude,
                longitude = longitude,
                accuracy = accuracy,
                presets = presets
            )
            _uiState.value = result.fold(
                onSuccess = { saveResult ->
                    refreshRecentTexts()
                    WatermarkUiState.Success(saveResult)
                },
                onFailure = { error ->
                    WatermarkUiState.Error(error.localizedMessage ?: "Ошибка при обработке фото")
                }
            )
        }
    }

    fun resetState() {
        _uiState.value = WatermarkUiState.Idle
    }
}
