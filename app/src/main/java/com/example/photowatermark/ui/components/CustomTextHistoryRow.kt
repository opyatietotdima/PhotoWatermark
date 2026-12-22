package com.example.photowatermark.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Блок истории кастомного текста: показывает до 5 последних уникальных вариантов в строчку.
 */
@Composable
fun CustomTextHistoryRow(
    recentTexts: List<String>,
    onTextSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (recentTexts.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Последние варианты (нажмите для выбора):",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
        ) {
            items(recentTexts) { text ->
                AssistChip(
                    onClick = { onTextSelected(text) },
                    label = { Text(text) }
                )
            }
        }
    }
}
