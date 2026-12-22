package com.example.photowatermark.domain

import java.io.File

/**
 * Результат сохранения водяного знака во внутреннюю память и галерею.
 */
data class SavePhotoResult(
    val internalFile: File,
    val galleryUriString: String?,
    val watermarkPhoto: WatermarkPhoto
)

interface PhotoRepository {
    suspend fun saveWatermarkPhoto(photo: WatermarkPhoto): SavePhotoResult
}
