package com.example.photowatermark.ui.dialogs

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.photowatermark.domain.AddressFormatOption
import com.example.photowatermark.domain.CoordinateFormatOption
import com.example.photowatermark.domain.DateFormatOption
import com.example.photowatermark.domain.ResolutionOption
import com.example.photowatermark.domain.StampPositionOption
import com.example.photowatermark.domain.TextColorOption
import com.example.photowatermark.domain.TextSizeOption
import com.example.photowatermark.domain.TextStyleOption
import com.example.photowatermark.domain.WatermarkLineType
import com.example.photowatermark.domain.WatermarkPresets
import java.io.File
import java.io.FileOutputStream

private fun WatermarkPresets.isLineActive(lineType: WatermarkLineType): Boolean {
    return when (lineType) {
        WatermarkLineType.DATE_TIME -> dateFormat != DateFormatOption.NONE
        WatermarkLineType.ADDRESS -> addressFormat != AddressFormatOption.NONE
        WatermarkLineType.COORDINATES -> true
        WatermarkLineType.CUSTOM_TEXT -> enableCustomText
    }
}

/**
 * Диалог "Настройки" с выбором папки сохранения (OpenDocumentTree) и персистентными правами.
 */
@Composable
fun StampSettingsDialog(
    presets: WatermarkPresets,
    onPresetsChanged: (WatermarkPresets) -> Unit,
    onSetLogoFile: (File?) -> Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var activeSelectionDialog by remember { mutableStateOf<SelectionDialogType?>(null) }
    var logoErrorMessage by remember { mutableStateOf<String?>(null) }

    // Лаунчер выбора папки с сохранением персистентных прав
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, takeFlags)
                onPresetsChanged(presets.copy(customFolderUri = uri.toString()))
            } catch (_: Exception) {
                onPresetsChanged(presets.copy(customFolderUri = uri.toString()))
            }
        }
    }

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileResult = try {
                val inputStream = context.contentResolver.openInputStream(uri)
                val tempFile = File(context.cacheDir, "selected_logo_${System.currentTimeMillis()}.png")
                FileOutputStream(tempFile).use { out ->
                    inputStream?.copyTo(out)
                }
                tempFile
            } catch (_: Exception) {
                null
            }

            if (fileResult != null) {
                val success = onSetLogoFile(fileResult)
                logoErrorMessage = if (!success) "Размер логотипа не должен превышать 1 МБ!" else null
            } else {
                logoErrorMessage = "Ошибка при загрузке файла логотипа"
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(8.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE0F7FA))
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Настройки",
                        color = Color(0xFF00A8E8),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // --- ВЫБОР ПАПКИ СОХРАНЕНИЯ (SAF) ---
                    Text("📁 Папка сохранения фото", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (presets.customFolderUri != null) "Папка: ${presets.customFolderUri}" else "По умолчанию: Галерея (Pictures/PhotoWatermark)",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { folderPickerLauncher.launch(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Выбрать папку", fontSize = 13.sp)
                        }

                        if (presets.customFolderUri != null) {
                            OutlinedButton(
                                onClick = { onPresetsChanged(presets.copy(customFolderUri = null)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Сбросить", fontSize = 13.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    // --- ЧЕК-БОКС «РИСОВАТЬ НА ФОТО» ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Рисовать на фото", fontWeight = FontWeight.Bold)
                            Text("Редактировать пальцем после съемки", fontSize = 12.sp, color = Color.Gray)
                        }
                        Switch(
                            checked = presets.enableDrawing,
                            onCheckedChange = { checked ->
                                onPresetsChanged(presets.copy(enableDrawing = checked))
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    val activeLinesSummary = presets.lineOrder
                        .filter { presets.isLineActive(it) }
                        .joinToString(" ➔ ") { it.displayName }

                    SettingSelectorRow(
                        label = "Изменить порядок текста",
                        valueText = if (activeLinesSummary.isBlank()) "Нет активных элементов" else activeLinesSummary,
                        onClick = { activeSelectionDialog = SelectionDialogType.LINE_ORDER }
                    )

                    SettingSelectorRow(
                        label = "Цвет шрифта",
                        valueText = presets.textColor.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.TEXT_COLOR }
                    )

                    SettingSelectorRow(
                        label = "Размер текста",
                        valueText = "Размер текста (${presets.textSize.displayName})",
                        onClick = { activeSelectionDialog = SelectionDialogType.TEXT_SIZE }
                    )

                    SettingSelectorRow(
                        label = "Шрифт",
                        valueText = presets.textStyle.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.TEXT_STYLE }
                    )

                    SettingSelectorRow(
                        label = "Позиция штампа",
                        valueText = presets.stampPosition.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.STAMP_POSITION }
                    )

                    SettingSelectorRow(
                        label = "Дата и Время",
                        valueText = presets.dateFormat.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.DATE_FORMAT }
                    )

                    SettingSelectorRow(
                        label = "Адрес",
                        valueText = presets.addressFormat.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.ADDRESS_FORMAT }
                    )

                    SettingSelectorRow(
                        label = "Геоданные (GPS)",
                        valueText = presets.coordinateFormat.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.COORDINATE_FORMAT }
                    )

                    SettingSelectorRow(
                        label = "Разрешение снимка",
                        valueText = presets.resolutionOption.displayName,
                        onClick = { activeSelectionDialog = SelectionDialogType.RESOLUTION }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Логотип приложения", fontWeight = FontWeight.Bold)
                            if (presets.customLogoFile != null) {
                                Text(
                                    "Файл: ${presets.customLogoFile.name} (${presets.customLogoFile.length() / 1024} КБ)",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                        Button(
                            onClick = { logoPickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8))
                        ) {
                            Text("Загрузить")
                        }
                    }

                    logoErrorMessage?.let { error ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Включить кастомный текст", fontWeight = FontWeight.Bold)
                        Switch(
                            checked = presets.enableCustomText,
                            onCheckedChange = { checked ->
                                onPresetsChanged(presets.copy(enableCustomText = checked))
                            }
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8))
                    ) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }

    activeSelectionDialog?.let { type ->
        if (type == SelectionDialogType.LINE_ORDER) {
            ReorderLineOrderDialog(
                presets = presets,
                onSaveOrder = { newFullOrder ->
                    onPresetsChanged(presets.copy(lineOrder = newFullOrder))
                    activeSelectionDialog = null
                },
                onDismiss = { activeSelectionDialog = null }
            )
        } else {
            RadioSelectionListDialog(
                type = type,
                presets = presets,
                onSelect = { updated ->
                    onPresetsChanged(updated)
                    activeSelectionDialog = null
                },
                onDismiss = { activeSelectionDialog = null }
            )
        }
    }
}

@Composable
private fun SettingSelectorRow(
    label: String,
    valueText: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(text = label, fontSize = 13.sp, color = Color.Gray)
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = valueText, fontSize = 15.sp, color = Color.Black, maxLines = 1)
            Text(text = "▼", fontSize = 12.sp, color = Color(0xFF00A8E8))
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = Color(0xFFE0E0E0))
    }
}

private enum class SelectionDialogType {
    LINE_ORDER,
    DATE_FORMAT,
    ADDRESS_FORMAT,
    COORDINATE_FORMAT,
    RESOLUTION,
    STAMP_POSITION,
    TEXT_COLOR,
    TEXT_SIZE,
    TEXT_STYLE
}

@Composable
private fun ReorderLineOrderDialog(
    presets: WatermarkPresets,
    onSaveOrder: (List<WatermarkLineType>) -> Unit,
    onDismiss: () -> Unit
) {
    val activeItemsOnly = remember(presets) {
        presets.lineOrder.filter { presets.isLineActive(it) }
    }

    var activeOrderList by remember(activeItemsOnly) { mutableStateOf(activeItemsOnly) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Порядок активных элементов",
                    color = Color(0xFF00A8E8),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(12.dp))

                if (activeOrderList.isEmpty()) {
                    Text(
                        text = "Нет активных элементов для переупорядочивания.",
                        color = Color.Gray,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    activeOrderList.forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${index + 1}. ${item.displayName}", fontSize = 15.sp)
                            Row {
                                if (index > 0) {
                                    IconButton(
                                        onClick = {
                                            val mutable = activeOrderList.toMutableList()
                                            val temp = mutable[index]
                                            mutable[index] = mutable[index - 1]
                                            mutable[index - 1] = temp
                                            activeOrderList = mutable
                                        }
                                    ) {
                                        Text("▲", color = Color(0xFF00A8E8), fontSize = 18.sp)
                                    }
                                }
                                if (index < activeOrderList.size - 1) {
                                    IconButton(
                                        onClick = {
                                            val mutable = activeOrderList.toMutableList()
                                            val temp = mutable[index]
                                            mutable[index] = mutable[index + 1]
                                            mutable[index + 1] = temp
                                            activeOrderList = mutable
                                        }
                                    ) {
                                        Text("▼", color = Color(0xFF00A8E8), fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            val activeIterator = activeOrderList.iterator()
                            val fullUpdatedList = presets.lineOrder.map { item ->
                                if (presets.isLineActive(item) && activeIterator.hasNext()) {
                                    activeIterator.next()
                                } else {
                                    item
                                }
                            }
                            onSaveOrder(fullUpdatedList)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00A8E8))
                    ) {
                        Text("Применить")
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioSelectionListDialog(
    type: SelectionDialogType,
    presets: WatermarkPresets,
    onSelect: (WatermarkPresets) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val title = when (type) {
                    SelectionDialogType.LINE_ORDER -> "Порядок строк"
                    SelectionDialogType.DATE_FORMAT -> "Формат даты и времени"
                    SelectionDialogType.ADDRESS_FORMAT -> "Формат адреса"
                    SelectionDialogType.COORDINATE_FORMAT -> "Формат координат"
                    SelectionDialogType.RESOLUTION -> "Разрешение снимка"
                    SelectionDialogType.STAMP_POSITION -> "Позиция штампа"
                    SelectionDialogType.TEXT_COLOR -> "Цвет шрифта"
                    SelectionDialogType.TEXT_SIZE -> "Размер текста"
                    SelectionDialogType.TEXT_STYLE -> "Шрифт"
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFE0F7FA))
                        .padding(16.dp)
                ) {
                    Text(title, color = Color(0xFF00A8E8), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .selectableGroup()
                ) {
                    when (type) {
                        SelectionDialogType.DATE_FORMAT -> {
                            DateFormatOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.dateFormat == option,
                                    onSelect = { onSelect(presets.copy(dateFormat = option)) }
                                )
                            }
                        }
                        SelectionDialogType.ADDRESS_FORMAT -> {
                            AddressFormatOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.addressFormat == option,
                                    onSelect = { onSelect(presets.copy(addressFormat = option)) }
                                )
                            }
                        }
                        SelectionDialogType.COORDINATE_FORMAT -> {
                            CoordinateFormatOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.coordinateFormat == option,
                                    onSelect = { onSelect(presets.copy(coordinateFormat = option)) }
                                )
                            }
                        }
                        SelectionDialogType.RESOLUTION -> {
                            ResolutionOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.resolutionOption == option,
                                    onSelect = { onSelect(presets.copy(resolutionOption = option)) }
                                )
                            }
                        }
                        SelectionDialogType.STAMP_POSITION -> {
                            StampPositionOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.stampPosition == option,
                                    onSelect = { onSelect(presets.copy(stampPosition = option)) }
                                )
                            }
                        }
                        SelectionDialogType.TEXT_COLOR -> {
                            TextColorOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.textColor == option,
                                    onSelect = { onSelect(presets.copy(textColor = option)) }
                                )
                            }
                        }
                        SelectionDialogType.TEXT_SIZE -> {
                            TextSizeOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.textSize == option,
                                    onSelect = { onSelect(presets.copy(textSize = option)) }
                                )
                            }
                        }
                        SelectionDialogType.TEXT_STYLE -> {
                            TextStyleOption.entries.forEach { option ->
                                RadioRow(
                                    text = option.displayName,
                                    selected = presets.textStyle == option,
                                    onSelect = { onSelect(presets.copy(textStyle = option)) }
                                )
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}

@Composable
private fun RadioRow(
    text: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = null)
    }
    HorizontalDivider(color = Color(0xFFF0F0F0))
}
