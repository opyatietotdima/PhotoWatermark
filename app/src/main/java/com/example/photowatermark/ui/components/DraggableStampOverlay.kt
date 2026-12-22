package com.example.photowatermark.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.photowatermark.domain.WatermarkPresets
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Оверлей свободного перетаскивания (Drag-and-Drop) штампа по экрану.
 * Задержка активации перетаскивания строго 2 секунды (2000 мс) удержания пальца.
 */
@Composable
fun DraggableStampOverlay(
    presets: WatermarkPresets,
    formattedLines: List<String>,
    onPositionChanged: (xFraction: Float, yFraction: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val parentWidthPx = with(density) { maxWidth.toPx() }
        val parentHeightPx = with(density) { maxHeight.toPx() }

        var isDraggingAllowed by remember { mutableStateOf(false) }
        var isPressing by remember { mutableStateOf(false) }

        var offsetX by remember { mutableFloatStateOf(parentWidthPx * (presets.offsetXFraction ?: 0.5f)) }
        var offsetY by remember { mutableFloatStateOf(parentHeightPx * (presets.offsetYFraction ?: 0.7f)) }

        // Таймер 2 секунды по ТЗ
        LaunchedEffect(isPressing) {
            if (isPressing) {
                delay(2000)
                isDraggingAllowed = true
            } else {
                isDraggingAllowed = false
            }
        }

        val borderColor by animateColorAsState(
            targetValue = if (isDraggingAllowed) Color(0xFF00A8E8) else Color.Transparent,
            label = "border"
        )

        val containerBg = if (isDraggingAllowed) Color(0xCC00A8E8) else Color(0xA0000000)

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressing = true
                            tryAwaitRelease()
                            isPressing = false
                            isDraggingAllowed = false
                        }
                    )
                }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = {
                            isPressing = false
                            isDraggingAllowed = false
                            if (parentWidthPx > 0 && parentHeightPx > 0) {
                                onPositionChanged(offsetX / parentWidthPx, offsetY / parentHeightPx)
                            }
                        },
                        onDragCancel = {
                            isPressing = false
                            isDraggingAllowed = false
                        },
                        onDrag = { change, dragAmount ->
                            if (isDraggingAllowed) {
                                change.consume()
                                offsetX = (offsetX + dragAmount.x).coerceIn(0f, parentWidthPx - 100f)
                                offsetY = (offsetY + dragAmount.y).coerceIn(0f, parentHeightPx - 100f)
                            }
                        }
                    )
                }
                .background(containerBg, RoundedCornerShape(8.dp))
                .border(2.dp, borderColor, RoundedCornerShape(8.dp))
                .padding(12.dp)
        ) {
            Column {
                if (isPressing && !isDraggingAllowed) {
                    Text(
                        text = "Удерживайте 2 сек для перетаскивания...",
                        color = Color(0xFFE0F7FA),
                        fontSize = 10.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                } else if (isDraggingAllowed) {
                    Text(
                        text = "Перетащите штамп в нужное место",
                        color = Color.Yellow,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                for (line in formattedLines) {
                    Text(
                        text = line,
                        color = Color.White,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
