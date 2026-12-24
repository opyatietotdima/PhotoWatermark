package com.example.photowatermark.domain

import java.io.File

/**
 * Настройки конфигурации штампа по ТЗ и скриншотам.
 */
data class WatermarkPresets(
    val dateFormat: DateFormatOption = DateFormatOption.DIGITS_DATE_TIME,
    val addressFormat: AddressFormatOption = AddressFormatOption.COUNTRY_ONLY,
    val coordinateFormat: CoordinateFormatOption = CoordinateFormatOption.DECIMAL_METERS,
    val resolutionOption: ResolutionOption = ResolutionOption.RES_3264_2448,
    val stampPosition: StampPositionOption = StampPositionOption.BOTTOM_RIGHT,
    val textColor: TextColorOption = TextColorOption.WHITE,
    val textSize: TextSizeOption = TextSizeOption.MEDIUM,
    val textStyle: TextStyleOption = TextStyleOption.DEFAULT,
    val showLogo: Boolean = false,
    val customLogoFile: File? = null,
    val enableCustomText: Boolean = false,
    val customText: String? = null,
    val offsetXFraction: Float? = null,
    val offsetYFraction: Float? = null,
    val lineOrder: List<WatermarkLineType> = listOf(
        WatermarkLineType.DATE_TIME,
        WatermarkLineType.ADDRESS,
        WatermarkLineType.COORDINATES,
        WatermarkLineType.CUSTOM_TEXT
    ),
    val enableDrawing: Boolean = false,
    val customFolderUri: String? = null
) {
    val showDate: Boolean get() = dateFormat != DateFormatOption.NONE
    val showTime: Boolean get() = dateFormat != DateFormatOption.NONE
    val showAddress: Boolean get() = addressFormat != AddressFormatOption.NONE
    val showLocation: Boolean get() = true
}
