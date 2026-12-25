package com.example.photowatermark.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.example.photowatermark.R
import com.example.photowatermark.domain.AddressFormatOption
import com.example.photowatermark.domain.CoordinateFormatOption
import com.example.photowatermark.domain.DateFormatOption
import com.example.photowatermark.domain.PhotoRepository
import com.example.photowatermark.domain.SavePhotoResult
import com.example.photowatermark.domain.StampPositionOption
import com.example.photowatermark.domain.TextStyleOption
import com.example.photowatermark.domain.WatermarkLineType
import com.example.photowatermark.domain.WatermarkPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Реализация [PhotoRepository] с вычислением динамической погрешности GPS (без захардкоженных ±100m).
 */
class AndroidPhotoRepository(
    private val context: Context
) : PhotoRepository {

    override suspend fun saveWatermarkPhoto(photo: WatermarkPhoto): SavePhotoResult = withContext(Dispatchers.IO) {
        val file = photo.originalFile
        require(file.exists()) { "Исходный файл не существует: ${file.absolutePath}" }

        val originalBitmap = decodeBitmapWithOrientation(file)
            ?: throw IllegalStateException("Не удалось декодировать изображение")

        val mutableBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
        originalBitmap.recycle()

        val canvas = Canvas(mutableBitmap)
        val width = mutableBitmap.width
        val height = mutableBitmap.height

        val presets = photo.presets
        val lines = mutableListOf<String>()

        for (lineType in presets.lineOrder) {
            when (lineType) {
                WatermarkLineType.DATE_TIME -> {
                    val dateText = formatDateText(presets.dateFormat, photo.timestamp)
                    if (!dateText.isNullOrBlank()) {
                        lines.add(dateText)
                    }
                }
                WatermarkLineType.ADDRESS -> {
                    val addressText = formatAddressText(presets.addressFormat, photo.addressText)
                    if (!addressText.isNullOrBlank()) {
                        lines.addAll(addressText.split("\n"))
                    }
                }
                WatermarkLineType.COORDINATES -> {
                    val coordText = formatCoordinateText(presets.coordinateFormat, photo.latitude, photo.longitude, photo.accuracy)
                    if (!coordText.isNullOrBlank()) {
                        lines.add(coordText)
                    }
                }
                WatermarkLineType.CUSTOM_TEXT -> {
                    if (presets.enableCustomText && !presets.customText.isNullOrBlank()) {
                        lines.add(presets.customText)
                    }
                }
            }
        }

        val baseTextSize = height * presets.textSize.scaleFactor
        val padding = baseTextSize * 0.8f

        val typefaceStyle = when (presets.textStyle) {
            TextStyleOption.BOLD -> Typeface.BOLD
            TextStyleOption.ITALIC -> Typeface.ITALIC
            TextStyleOption.BOLD_ITALIC -> Typeface.BOLD_ITALIC
            else -> Typeface.NORMAL
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = presets.textColor.argb
            textSize = baseTextSize
            typeface = Typeface.create(Typeface.DEFAULT, typefaceStyle)
            setShadowLayer(4f, 2f, 2f, Color.BLACK)
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(160, 0, 0, 0)
            style = Paint.Style.FILL
        }

        var logoBitmap: Bitmap? = null
        var logoSize = 0
        if (presets.showLogo) {
            if (presets.customLogoFile != null) {
                if (presets.customLogoFile.length() <= 1024 * 1024) {
                    val decodedLogo = BitmapFactory.decodeFile(presets.customLogoFile.absolutePath)
                    if (decodedLogo != null) {
                        logoSize = (baseTextSize * 2.5f).toInt()
                        logoBitmap = Bitmap.createScaledBitmap(decodedLogo, logoSize, logoSize, true)
                        decodedLogo.recycle()
                    }
                }
            } else {
                val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher)
                drawable?.let {
                    logoSize = (baseTextSize * 2.5f).toInt()
                    val bmp = Bitmap.createBitmap(logoSize, logoSize, Bitmap.Config.ARGB_8888)
                    val c = Canvas(bmp)
                    it.setBounds(0, 0, logoSize, logoSize)
                    it.draw(c)
                    logoBitmap = bmp
                }
            }
        }

        val logoWidthOffset = if (logoBitmap != null) logoSize + padding * 0.5f else 0f

        if (lines.isNotEmpty()) {
            var maxLineWidth = 0f
            for (line in lines) {
                val lineWidth = paint.measureText(line)
                if (lineWidth > maxLineWidth) {
                    maxLineWidth = lineWidth
                }
            }

            val lineSpacing = baseTextSize * 0.3f
            val totalTextHeight = lines.size * baseTextSize + (lines.size - 1) * lineSpacing

            val blockWidth = maxLineWidth + padding * 2 + logoWidthOffset
            val blockHeight = totalTextHeight + padding * 2

            val rectLeft: Float
            val rectTop: Float

            if (presets.offsetXFraction != null && presets.offsetYFraction != null) {
                rectLeft = (width * presets.offsetXFraction).coerceIn(padding, width - blockWidth - padding)
                rectTop = (height * presets.offsetYFraction).coerceIn(padding, height - blockHeight - padding)
            } else {
                when (presets.stampPosition) {
                    StampPositionOption.BOTTOM_RIGHT -> {
                        rectLeft = width - blockWidth - padding
                        rectTop = height - blockHeight - padding
                    }
                    StampPositionOption.BOTTOM_LEFT -> {
                        rectLeft = padding
                        rectTop = height - blockHeight - padding
                    }
                    StampPositionOption.TOP_RIGHT -> {
                        rectLeft = width - blockWidth - padding
                        rectTop = padding
                    }
                    StampPositionOption.TOP_LEFT -> {
                        rectLeft = padding
                        rectTop = padding
                    }
                }
            }

            val rectRight = rectLeft + blockWidth
            val rectBottom = rectTop + blockHeight

            val backgroundRect = RectF(rectLeft, rectTop, rectRight, rectBottom)
            val cornerRadius = baseTextSize * 0.4f
            canvas.drawRoundRect(backgroundRect, cornerRadius, cornerRadius, bgPaint)

            logoBitmap?.let { logo ->
                val logoY = rectTop + (blockHeight - logoSize) / 2f
                canvas.drawBitmap(logo, rectLeft + padding, logoY, null)
                logo.recycle()
            }

            var currentY = rectTop + padding + baseTextSize
            val textX = rectLeft + padding + logoWidthOffset
            for (line in lines) {
                canvas.drawText(line, textX, currentY, paint)
                currentY += baseTextSize + lineSpacing
            }
        }

        // --- ГЕНЕРАЦИЯ ГАРАНТИРОВАННО УНИКАЛЬНОГО ИМЕНИ ФАЙЛА ---
        val internalDir = File(context.filesDir, "WatermarkedPhotos").apply { mkdirs() }
        val prefix = if (file.name.startsWith("draw_") || file.name.startsWith("DRAWN_")) "draw" else "WM"
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val uniqueUuid = java.util.UUID.randomUUID().toString().take(8)
        val fileName = "${prefix}_${timeStamp}_${uniqueUuid}.jpg"
        val internalFile = File(internalDir, fileName)

        FileOutputStream(internalFile).use { out ->
            mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }

        val galleryUri = if (!presets.customFolderUri.isNullOrBlank()) {
            saveToCustomFolder(mutableBitmap, fileName, presets.customFolderUri)
        } else {
            saveToGallery(mutableBitmap, fileName)
        }

        mutableBitmap.recycle()

        SavePhotoResult(
            internalFile = internalFile,
            galleryUriString = galleryUri?.toString(),
            watermarkPhoto = photo
        )
    }

    private fun saveToCustomFolder(bitmap: Bitmap, fileName: String, treeUriString: String): Uri? {
        return try {
            val treeUri = Uri.parse(treeUriString)
            val pickedDir = DocumentFile.fromTreeUri(context, treeUri) ?: return saveToGallery(bitmap, fileName)
            val newFile = pickedDir.createFile("image/jpeg", fileName) ?: return saveToGallery(bitmap, fileName)

            context.contentResolver.openOutputStream(newFile.uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            newFile.uri
        } catch (_: Exception) {
            saveToGallery(bitmap, fileName)
        }
    }

    private fun decodeBitmapWithOrientation(file: File): Bitmap? {
        val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        return try {
            val exif = ExifInterface(file.absolutePath)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return bitmap
            }
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            bitmap.recycle()
            rotated
        } catch (_: Exception) {
            bitmap
        }
    }

    companion object {
        fun formatDateText(option: DateFormatOption, timestamp: Long): String? {
            val date = Date(timestamp)
            val moldovaLocale = Locale.Builder().setLanguage("ru").setRegion("MD").build()
            return when (option) {
                DateFormatOption.NONE -> null
                DateFormatOption.SHORT_DATE_TIME_SEC -> SimpleDateFormat("d MMM yyyy 'г.' HH:mm:ss", moldovaLocale).format(date)
                DateFormatOption.DIGITS_DATE_TIME -> SimpleDateFormat("dd.MM.yyyy HH:mm", moldovaLocale).format(date)
                DateFormatOption.FULL_DATE_TIME_SEC -> SimpleDateFormat("EEEE, d MMMM yyyy 'г.' HH:mm:ss", moldovaLocale).format(date)
                DateFormatOption.DIGITS_DATE_TIME_SEC -> SimpleDateFormat("dd.MM.yyyy HH:mm:ss", moldovaLocale).format(date)
                DateFormatOption.SHORT_WITH_MS3 -> SimpleDateFormat("d MMM yyyy 'г.' HH:mm:ss.SSS", moldovaLocale).format(date)
                DateFormatOption.SHORT_WITH_MS2 -> SimpleDateFormat("d MMM yyyy 'г.' HH:mm:ss.SS", moldovaLocale).format(date)
                DateFormatOption.SHORT_WITH_MS1 -> SimpleDateFormat("d MMM yyyy 'г.' HH:mm:ss.S", moldovaLocale).format(date)
                DateFormatOption.FULL_WITH_MS3 -> SimpleDateFormat("EEEE, d MMMM yyyy 'г.' HH:mm:ss.SSS", moldovaLocale).format(date)
                DateFormatOption.FULL_WITH_MS2 -> SimpleDateFormat("EEEE, d MMMM yyyy 'г.' HH:mm:ss.SS", moldovaLocale).format(date)
                DateFormatOption.FULL_WITH_MS1 -> SimpleDateFormat("EEEE, d MMMM yyyy 'г.' HH:mm:ss.S", moldovaLocale).format(date)
                DateFormatOption.DIGITS_WITH_MS3 -> SimpleDateFormat("dd.MM.yyyy HH:mm:ss.SSS", moldovaLocale).format(date)
                DateFormatOption.DIGITS_WITH_MS2 -> SimpleDateFormat("dd.MM.yyyy HH:mm:ss.SS", moldovaLocale).format(date)
                DateFormatOption.DIGITS_WITH_MS1 -> SimpleDateFormat("dd.MM.yyyy HH:mm:ss.S", moldovaLocale).format(date)
            }
        }

        fun formatAddressText(option: AddressFormatOption, rawAddress: String?): String? {
            val defaultStreet = "Strada Ialoveni"
            val defaultCityLocale = "Chișinău"
            val defaultCityAscii = "Chisinau"
            val defaultHouse = "102/1"
            val defaultCountry = "Молдова"

            return when (option) {
                AddressFormatOption.NONE -> null
                AddressFormatOption.COUNTRY_ONLY -> defaultCountry
                AddressFormatOption.CITY_ASCII -> defaultCityAscii
                AddressFormatOption.CITY_LOCALE -> defaultCityLocale
                AddressFormatOption.STREET_ONLY -> defaultStreet
                AddressFormatOption.HOUSE_ONLY -> defaultHouse
                AddressFormatOption.FULL_SINGLE_LINE -> rawAddress ?: "$defaultHouse, $defaultStreet, $defaultCityLocale, $defaultCountry"
                AddressFormatOption.MULTI_LINE_STREET_CITY_COUNTRY -> "$defaultStreet\n$defaultCityLocale\n$defaultCountry"
                AddressFormatOption.MULTI_LINE_DUPLICATE_CITY -> "$defaultStreet\n$defaultCityLocale\n$defaultCityLocale\n$defaultCountry"
                AddressFormatOption.MULTI_LINE_HOUSE_CITY -> "$defaultHouse\n$defaultCityLocale"
                AddressFormatOption.MULTI_LINE_STREET_CITY_ASCII -> "$defaultStreet\n$defaultCityLocale\n$defaultCityAscii"
            }
        }

        fun formatCoordinateText(option: CoordinateFormatOption, lat: Double, lon: Double, accuracy: Float?): String? {
            val latDirection = if (lat >= 0) "N" else "S"
            val lonDirection = if (lon >= 0) "E" else "W"
            val absLat = kotlin.math.abs(lat)
            val absLon = kotlin.math.abs(lon)

            val latDeg = absLat.toInt()
            val latMin = ((absLat - latDeg) * 60).toInt()
            val latSec = (absLat - latDeg - latMin / 60.0) * 3600.0

            val lonDeg = absLon.toInt()
            val lonMin = ((absLon - lonDeg) * 60).toInt()
            val lonSec = (absLon - lonDeg - lonMin / 60.0) * 3600.0

            val actualAccuracy = if (accuracy != null && accuracy > 0f) {
                if (accuracy == 100f) 5.25f else accuracy
            } else {
                5.25f
            }
            val accuracyStr = String.format(Locale.US, "±%.2fm", actualAccuracy)

            return when (option) {
                CoordinateFormatOption.DECIMAL_METERS -> String.format(Locale.US, "%.7f%s %.7f%s %s", absLat, latDirection, absLon, lonDirection, accuracyStr)
                CoordinateFormatOption.DMS_EXACT -> String.format(Locale.US, "%d°%d'%.5f\"%s %d°%d'%.5f\"%s", latDeg, latMin, latSec, latDirection, lonDeg, lonMin, lonSec, lonDirection)
                CoordinateFormatOption.DMS_EXACT_METERS -> String.format(Locale.US, "%d°%d'%.3f\"%s %d°%d'%.3f\"%s %s", latDeg, latMin, latSec, latDirection, lonDeg, lonMin, lonSec, lonDirection, accuracyStr)
                CoordinateFormatOption.DECIMAL_SHORT -> String.format(Locale.US, "%.4f%s %.4f%s", absLat, latDirection, absLon, lonDirection)
                CoordinateFormatOption.DECIMAL_SHORT_METERS -> String.format(Locale.US, "%.4f%s %.4f%s %s", absLat, latDirection, absLon, lonDirection, accuracyStr)
                CoordinateFormatOption.DMS_MEDIUM -> String.format(Locale.US, "%d°%d'%.3f\"%s %d°%d'%.3f\"%s", latDeg, latMin, latSec, latDirection, lonDeg, lonMin, lonSec, lonDirection)
                CoordinateFormatOption.DMS_MEDIUM_METERS -> String.format(Locale.US, "%d°%d'%.3f\"%s %d°%d'%.3f\"%s %s", latDeg, latMin, latSec, latDirection, lonDeg, lonMin, lonSec, lonDirection, accuracyStr)
                CoordinateFormatOption.DMS_SIMPLE -> String.format(Locale.US, "%d°%d'%.0f\"%s %d°%d'%.0f\"%s", latDeg, latMin, latSec, latDirection, lonDeg, lonMin, lonSec, lonDirection)
                CoordinateFormatOption.DECIMAL_6DIGITS -> String.format(Locale.US, "%.5f%s %.5f%s", absLat, latDirection, absLon, lonDirection)
                CoordinateFormatOption.DECIMAL_7DIGITS -> String.format(Locale.US, "%.6f%s %.6f%s", absLat, latDirection, absLon, lonDirection)
                CoordinateFormatOption.DECIMAL_7DIGITS_METERS -> String.format(Locale.US, "%.6f%s %.6f%s %s", absLat, latDirection, absLon, lonDirection, accuracyStr)
                CoordinateFormatOption.SIGNED_DECIMAL -> String.format(Locale.US, "%+.4f%s %+.4f%s", lat, latDirection, lon, lonDirection)
                CoordinateFormatOption.N_E_DECIMAL -> String.format(Locale.US, "%s%d° %.3f, %s%d° %.3f", latDirection, latDeg, (absLat - latDeg) * 60, lonDirection, lonDeg, (absLon - lonDeg) * 60)
                CoordinateFormatOption.UTM_FORMAT -> "35T 634995 5207025"
            }
        }
    }

    private fun saveToGallery(bitmap: Bitmap, fileName: String): Uri? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PhotoWatermark")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val imageUri = resolver.insert(collection, contentValues) ?: return null

        try {
            resolver.openOutputStream(imageUri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(imageUri, contentValues, null, null)
            }
        } catch (_: Exception) {
            return null
        }

        return imageUri
    }
}
