package com.supreme.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.supreme.player.data.model.formatAsDuration
import com.supreme.player.ui.theme.CyberTextSecondary
import com.supreme.player.ui.theme.CyberYellow
import com.supreme.player.ui.theme.NeonCyan
import com.supreme.player.ui.theme.SupremeTheme

/**
 * Custom neon draggable SeekBar with subtle unplayed track backdrop,
 * thin glowing bloom, angular diamond/bevel thumb, and tabular monospace timers.
 */
@Composable
fun CyberSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = CyberYellow,
    trackBackgroundColor: Color = Color(0xFF282D3E)
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val fraction = if (isDragging) dragFraction else liveFraction
    val displayPosMs = if (isDragging) (dragFraction * safeDuration).toLong() else positionMs

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectTapGestures { offset ->
                        val next = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeekTo((next * safeDuration).toLong())
                    }
                }
                .pointerInput(durationMs) {
                    if (durationMs <= 0L) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeekTo((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    )
                }
        ) {
            val midY = size.height / 2f
            val trackHeight = 3.5.dp.toPx()
            val playedWidth = size.width * fraction

            // Subtle unplayed track background
            drawRect(
                color = trackBackgroundColor,
                topLeft = Offset(0f, midY - trackHeight / 2f),
                size = Size(size.width, trackHeight)
            )

            // Soft neon halo under the played portion
            if (playedWidth > 0f) {
                val glowHeight = 9.dp.toPx()
                drawRect(
                    color = accentColor.copy(alpha = if (isDragging) 0.34f else 0.20f),
                    topLeft = Offset(0f, midY - glowHeight / 2f),
                    size = Size(playedWidth, glowHeight)
                )
                drawRect(
                    color = accentColor,
                    topLeft = Offset(0f, midY - trackHeight / 2f),
                    size = Size(playedWidth, trackHeight)
                )
            }

            // Angular cut-corner / diamond thumb
            val halfW = if (isDragging) 7.dp.toPx() else 5.dp.toPx()
            val halfH = if (isDragging) 10.dp.toPx() else 8.dp.toPx()
            val thumbX = playedWidth.coerceIn(halfW, (size.width - halfW).coerceAtLeast(halfW))
            val thumbPath = Path().apply {
                moveTo(thumbX - halfW, midY - halfH + 3.dp.toPx())
                lineTo(thumbX - halfW + 3.dp.toPx(), midY - halfH)
                lineTo(thumbX + halfW, midY - halfH)
                lineTo(thumbX + halfW, midY + halfH - 3.dp.toPx())
                lineTo(thumbX + halfW - 3.dp.toPx(), midY + halfH)
                lineTo(thumbX - halfW, midY + halfH)
                close()
            }
            drawPath(path = thumbPath, color = accentColor)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayPosMs.formatAsDuration(),
                style = SupremeTheme.technical.duration,
                color = if (isDragging) accentColor else NeonCyan
            )
            Text(
                text = durationMs.formatAsDuration(),
                style = SupremeTheme.technical.duration,
                color = CyberTextSecondary
            )
        }
    }
}
