package com.example.photowatermark.domain

import java.io.File

/**
 * UseCase для полного цикла обработки снимка:
 * 1. Сохранение текста в историю (при наличии).
 * 2. Геокодирование адреса (если активен пресет).
 * 3. Формирование штампа и двойное сохранение.
 */
class ProcessWatermarkPhotoUseCase(
    private val addressRepository: AddressRepository,
    private val photoRepository: PhotoRepository,
    private val textHistoryRepository: TextHistoryRepository
) {
    suspend operator fun invoke(
        photoFile: File,
        latitude: Double,
        longitude: Double,
        presets: WatermarkPresets,
        timestamp: Long = System.currentTimeMillis()
    ): Result<SavePhotoResult> {
        return runCatching {
            if (presets.enableCustomText && !presets.customText.isNullOrBlank()) {
                textHistoryRepository.saveText(presets.customText.trim())
            }

            val addressText = if (presets.showAddress) {
                addressRepository.getAddress(latitude, longitude)
            } else null

            val watermarkPhoto = WatermarkPhoto(
                originalFile = photoFile,
                latitude = latitude,
                longitude = longitude,
                timestamp = timestamp,
                addressText = addressText,
                presets = presets
            )

            photoRepository.saveWatermarkPhoto(watermarkPhoto)
        }
    }
}
