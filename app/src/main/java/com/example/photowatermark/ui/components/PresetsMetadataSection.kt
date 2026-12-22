package com.example.photowatermark.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.photowatermark.domain.AddressFormatOption
import com.example.photowatermark.domain.DateFormatOption
import com.example.photowatermark.domain.WatermarkPresets

/**
 * Блок 2: Пресеты и метаданные (чек-боксы логотипа, даты, времени, адреса, GPS и кастомного текста).
 */
@Composable
fun PresetsMetadataSection(
    presets: WatermarkPresets,
    onPresetsChanged: ((WatermarkPresets) -> WatermarkPresets) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "⚙️ Пресеты и метаданные штампа",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            CheckboxRow(
                text = "Дата и Время съемки",
                checked = presets.showDate,
                onCheckedChange = { checked ->
                    onPresetsChanged {
                        if (checked) it.copy(dateFormat = DateFormatOption.DIGITS_DATE_TIME)
                        else it.copy(dateFormat = DateFormatOption.NONE)
                    }
                }
            )

            CheckboxRow(
                text = "Текстовый адрес (Молдова)",
                checked = presets.showAddress,
                onCheckedChange = { checked ->
                    onPresetsChanged {
                        if (checked) it.copy(addressFormat = AddressFormatOption.COUNTRY_ONLY)
                        else it.copy(addressFormat = AddressFormatOption.NONE)
                    }
                }
            )

            CheckboxRow(
                text = "Логотип приложения",
                checked = presets.showLogo,
                onCheckedChange = { checked ->
                    onPresetsChanged { it.copy(showLogo = checked) }
                }
            )

            CheckboxRow(
                text = "Включить свой кастомный текст",
                checked = presets.enableCustomText,
                onCheckedChange = { checked ->
                    onPresetsChanged { it.copy(enableCustomText = checked) }
                }
            )
        }
    }
}

@Composable
private fun CheckboxRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
