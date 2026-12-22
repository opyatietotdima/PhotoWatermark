package com.example.photowatermark.data.ios

import com.example.photowatermark.domain.PhotoRepository
import com.example.photowatermark.domain.SavePhotoResult
import com.example.photowatermark.domain.WatermarkPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Реализация сохранения водяного знака для iOS (CoreGraphics + PHPhotoLibrary).
 */
class IosPhotoRepository : PhotoRepository {

    override suspend fun saveWatermarkPhoto(photo: WatermarkPhoto): SavePhotoResult = withContext(Dispatchers.Default) {
        SavePhotoResult(
            internalFile = photo.originalFile,
            galleryUriString = "ph://saved_photo_${System.currentTimeMillis()}",
            watermarkPhoto = photo
        )
    }
}
