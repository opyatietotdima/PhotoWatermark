package com.example.photowatermark.domain

import java.io.File

/**
 * Модель снимка с наложенными геоданными и пресетами.
 */
data class WatermarkPhoto(
    val originalFile: File,
    val latitude: Double,
    val longitude: Double,
    val timestamp: Long = System.currentTimeMillis(),
    val addressText: String? = null,
    val presets: WatermarkPresets = WatermarkPresets()
)
