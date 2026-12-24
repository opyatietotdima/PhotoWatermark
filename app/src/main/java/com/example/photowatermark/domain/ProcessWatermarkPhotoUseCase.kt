package com.example.photowatermark.domain

import java.io.File

/**
 * UseCase для полного цикла обработки снимка с точностью GPS.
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
        accuracy: Float? = null,
        presets: WatermarkPresets = WatermarkPresets(),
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
                accuracy = accuracy,
                timestamp = timestamp,
                addressText = addressText,
                presets = presets
            )

            photoRepository.saveWatermarkPhoto(watermarkPhoto)
        }
    }
}
