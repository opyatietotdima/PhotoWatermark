package com.example.photowatermark.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.photowatermark.data.LocationProvider
import com.example.photowatermark.presentation.WatermarkUiState
import com.example.photowatermark.presentation.WatermarkViewModel
import com.example.photowatermark.ui.components.CustomTextHistoryRow
import com.example.photowatermark.ui.components.DraggableStampOverlay
import com.example.photowatermark.ui.dialogs.StampSettingsDialog
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatermarkScreen(
    viewModel: WatermarkViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val presets by viewModel.presets.collectAsState()
    val recentTexts by viewModel.recentTexts.collectAsState()

    val scope = rememberCoroutineScope()
    val locationProvider = remember { LocationProvider(context) }

    var tempPhotoFile by remember { mutableStateOf<File?>(null) }
    var tempPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Состояние холста рисования
    var isDrawingActive by remember { mutableStateOf(false) }
    var tempCleanCacheFile by remember { mutableStateOf<File?>(null) }
    var currentLat by remember { mutableStateOf(47.0029789) }
    var currentLon by remember { mutableStateOf(28.7757716) }
    var currentAccuracy by remember { mutableStateOf<Float?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempPhotoFile != null) {
            val file = tempPhotoFile!!
            scope.launch {
                val location = locationProvider.getCurrentLocation()
                val lat = location?.latitude ?: 47.0029789
                val lon = location?.longitude ?: 28.7757716
                val acc = location?.accuracy
                currentLat = lat
                currentLon = lon
                currentAccuracy = acc

                if (presets.enableDrawing) {
                    tempCleanCacheFile = file
                    isDrawingActive = true
                    // 1. Автоматически сохраняем ЧИСТОЕ фото с водяным знаком (Файл 1)
                    viewModel.saveCleanWatermarkPhotoSilently(
                        photoFile = file,
                        latitude = lat,
                        longitude = lon,
                        accuracy = acc
                    )
                } else {
                    viewModel.onPhotoCaptured(
                        photoFile = file,
                        latitude = lat,
                        longitude = lon,
                        accuracy = acc
                    )
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        val locationGranted = (permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false) ||
                (permissions[Manifest.permission.ACCESS_COARSE_LOCATION] ?: false)

        if (cameraGranted && locationGranted) {
            val (file, uri) = createTempImageFile(context)
            tempPhotoFile = file
            tempPhotoUri = uri
            takePictureLauncher.launch(uri)
        } else {
            Toast.makeText(
                context,
                "Необходимы разрешения для камеры и геолокации",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun launchCameraFlow() {
        val cameraGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val locationGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (cameraGranted && locationGranted) {
            val (file, uri) = createTempImageFile(context)
            tempPhotoFile = file
            tempPhotoUri = uri
            takePictureLauncher.launch(uri)
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.CAMERA,
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    if (isDrawingActive && tempCleanCacheFile != null) {
        DrawingEditorScreen(
            basePhotoFile = tempCleanCacheFile!!,
            onDrawingCompleted = { mergedFile ->
                isDrawingActive = false
                viewModel.onPhotoCaptured(
                    photoFile = mergedFile,
                    latitude = currentLat,
                    longitude = currentLon,
                    accuracy = currentAccuracy
                )
            },
            onCancel = {
                isDrawingActive = false
            }
        )
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Photo Watermark", fontWeight = FontWeight.Bold, color = Color(0xFF00A8E8)) },
                actions = {
                    Button(
                        onClick = { showSettingsDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8)),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text("⚙️ Настройки", color = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFE0F7FA)
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            when (val state = uiState) {
                is WatermarkUiState.Idle -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F7FA))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "💡 Информация о пресетах:",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0288D1)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("• Дата: ${presets.dateFormat.displayName}")
                                Text("• Адрес: ${presets.addressFormat.displayName}")
                                Text("• GPS: ${presets.coordinateFormat.displayName}")
                                Text("• Разрешение: ${presets.resolutionOption.displayName}")
                                Text("• Кастомный текст: ${if (presets.enableCustomText) "Включен" else "Выключен"}")

                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = presets.enableDrawing,
                                        onCheckedChange = { checked ->
                                            viewModel.updatePresets { it.copy(enableDrawing = checked) }
                                        }
                                    )
                                    Text("Рисовать на фото после снимка", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            val formattedCoord = com.example.photowatermark.data.AndroidPhotoRepository.formatCoordinateText(
                                presets.coordinateFormat,
                                currentLat,
                                currentLon,
                                currentAccuracy
                            )
                            val sampleLines = listOfNotNull(
                                com.example.photowatermark.data.AndroidPhotoRepository.formatDateText(presets.dateFormat, System.currentTimeMillis()),
                                com.example.photowatermark.data.AndroidPhotoRepository.formatAddressText(presets.addressFormat, "Молдова"),
                                formattedCoord
                            )

                            DraggableStampOverlay(
                                presets = presets,
                                formattedLines = if (sampleLines.isEmpty()) listOf("Пример штампа") else sampleLines,
                                onPositionChanged = { xFrac, yFrac ->
                                    viewModel.setStampOffset(xFrac, yFrac)
                                }
                            )
                        }

                        Button(
                            onClick = { launchCameraFlow() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("📷 Сделать фото с водяным знаком", fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is WatermarkUiState.CustomTextInputNeeded -> {
                    var inputCustomText by remember { mutableStateOf(presets.customText ?: "") }

                    AlertDialog(
                        onDismissRequest = { /* Обязательное действие */ },
                        title = { Text("Кастомный текст", color = Color(0xFF00A8E8), fontWeight = FontWeight.Bold) },
                        text = {
                            Column {
                                OutlinedTextField(
                                    value = inputCustomText,
                                    onValueChange = { inputCustomText = it },
                                    label = { Text("Введите текст для штампа") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                CustomTextHistoryRow(
                                    recentTexts = recentTexts,
                                    onTextSelected = { selected ->
                                        inputCustomText = selected
                                    }
                                )
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    viewModel.confirmCustomTextAndProcess(
                                        photoFile = state.tempPhotoFile,
                                        latitude = state.latitude,
                                        longitude = state.longitude,
                                        customText = inputCustomText
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8))
                            ) {
                                Text("Сохранить и обработать")
                            }
                        }
                    )
                }

                is WatermarkUiState.Processing -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF00A8E8))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Применяем пресеты и сохраняем фото...",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is WatermarkUiState.Success -> {
                    val saveResult = state.result
                    val photo = saveResult.watermarkPhoto
                    val bitmap = remember(saveResult.internalFile.absolutePath) {
                        BitmapFactory.decodeFile(saveResult.internalFile.absolutePath)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Фото с водяным знаком",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(360.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0F7FA))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = "✅ Фото успешно сохранено:",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0288D1)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("📁 Файл приложения: ${saveResult.internalFile.name}")
                                if (!saveResult.galleryUriString.isNullOrBlank()) {
                                    Text("🖼️ Место сохранения: ${saveResult.galleryUriString}")
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Примененный формат:", fontWeight = FontWeight.Bold)
                                val photoDate = com.example.photowatermark.data.AndroidPhotoRepository.formatDateText(photo.presets.dateFormat, photo.timestamp)
                                val photoAddr = com.example.photowatermark.data.AndroidPhotoRepository.formatAddressText(photo.presets.addressFormat, photo.addressText)
                                val photoCoord = com.example.photowatermark.data.AndroidPhotoRepository.formatCoordinateText(
                                    photo.presets.coordinateFormat,
                                    photo.latitude,
                                    photo.longitude,
                                    photo.accuracy
                                )

                                photoDate?.let { Text("• Дата/Время: $it") }
                                photoAddr?.let { Text("• Адрес: $it") }
                                photoCoord?.let { Text("• GPS: $it") }
                                photo.presets.customText?.let {
                                    Text("• Текст: $it")
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = { viewModel.resetState() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8))
                        ) {
                            Text("Сделать еще одно фото")
                        }
                    }
                }

                is WatermarkUiState.Error -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "Ошибка: ${state.message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedButton(
                            onClick = { viewModel.resetState() }
                        ) {
                            Text("Вернуться")
                        }
                    }
                }
            }
        }

        if (showSettingsDialog) {
            StampSettingsDialog(
                presets = presets,
                onPresetsChanged = { transform -> viewModel.updatePresets { transform } },
                onSetLogoFile = { file -> viewModel.setCustomLogoFile(file) },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}

private fun createTempImageFile(context: Context): Pair<File, Uri> {
    val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
    val uniqueId = java.util.UUID.randomUUID().toString().take(8)
    val storageDir = context.getExternalFilesDir("Pictures")
    val file = File.createTempFile("JPEG_${timeStamp}_${uniqueId}_", ".jpg", storageDir)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    return Pair(file, uri)
}
