package com.supreme.player.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.supreme.player.ui.theme.CyberBorder
import com.supreme.player.ui.theme.CyberSurfaceElevated
import com.supreme.player.ui.theme.CyberTextSecondary
import com.supreme.player.ui.theme.CyberYellow
import com.supreme.player.ui.theme.SamuraiRed

/**
 * Angular CutCorner icon button aligned with the Samurai / Kiroshi design system.
 */
@Composable
fun CyberIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    cutSize: Dp = 8.dp,
    enabled: Boolean = true,
    backgroundColor: Color = CyberSurfaceElevated,
    borderColor: Color = CyberBorder,
    borderWidth: Dp = 1.dp,
    content: @Composable () -> Unit
) {
    val shape = CutCornerShape(cutSize)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backgroundColor)
            .border(borderWidth, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Reusable angular cover art container with monogram fallback when no artwork is embedded.
 */
@Composable
fun CyberArtwork(
    bitmap: Bitmap?,
    title: String,
    modifier: Modifier = Modifier,
    cutSize: Dp = 8.dp,
    borderColor: Color = CyberBorder,
    borderWidth: Dp = 1.dp,
    isHighlighted: Boolean = false,
    showCornerAccent: Boolean = true,
    isHero: Boolean = false
) {
    val shape = CutCornerShape(cutSize)

    Box(
        modifier = modifier
            .clip(shape)
            .background(CyberSurfaceElevated)
            .border(borderWidth, borderColor, shape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val monogram = title
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifEmpty { "SR" }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (isHero) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 22.dp.toPx()
                        var x = -size.height
                        while (x < size.width) {
                            drawLine(
                                color = CyberBorder.copy(alpha = 0.25f),
                                start = Offset(x, size.height),
                                end = Offset(x + size.height, 0f),
                                strokeWidth = 1.dp.toPx()
                            )
                            x += step
                        }
                    }
                }
                if (showCornerAccent) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(if (isHero) 14.dp else 4.dp)
                            .size(
                                width = if (isHero) 24.dp else 8.dp,
                                height = if (isHero) 3.dp else 2.dp
                            )
                            .background(if (isHighlighted) CyberYellow else SamuraiRed)
                    )
                }
                Text(
                    text = monogram,
                    style = if (isHero) {
                        MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Black)
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    color = if (isHighlighted) CyberYellow else CyberTextSecondary
                )
            }
        }
    }
}

@Composable
fun CyberPlayPauseGlyph(
    isPlaying: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (isPlaying) {
            val barWidth = size.width * 0.28f
            drawRect(
                color = tint,
                topLeft = Offset(size.width * 0.14f, size.height * 0.08f),
                size = Size(barWidth, size.height * 0.84f)
            )
            drawRect(
                color = tint,
                topLeft = Offset(size.width * 0.58f, size.height * 0.08f),
                size = Size(barWidth, size.height * 0.84f)
            )
        } else {
            val path = Path().apply {
                moveTo(size.width * 0.18f, size.height * 0.08f)
                lineTo(size.width * 0.90f, size.height * 0.50f)
                lineTo(size.width * 0.18f, size.height * 0.92f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

@Composable
fun CyberSkipGlyph(
    isNext: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.17f
        if (isNext) {
            val path = Path().apply {
                moveTo(size.width * 0.10f, size.height * 0.14f)
                lineTo(size.width * 0.68f, size.height * 0.50f)
                lineTo(size.width * 0.10f, size.height * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
            drawRect(
                color = tint,
                topLeft = Offset(size.width * 0.72f, size.height * 0.14f),
                size = Size(barWidth, size.height * 0.72f)
            )
        } else {
            drawRect(
                color = tint,
                topLeft = Offset(size.width * 0.11f, size.height * 0.14f),
                size = Size(barWidth, size.height * 0.72f)
            )
            val path = Path().apply {
                moveTo(size.width * 0.90f, size.height * 0.14f)
                lineTo(size.width * 0.32f, size.height * 0.50f)
                lineTo(size.width * 0.90f, size.height * 0.86f)
                close()
            }
            drawPath(path = path, color = tint)
        }
    }
}

@Composable
fun CyberShuffleGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(
            width = 1.9.dp.toPx(),
            cap = StrokeCap.Square,
            join = StrokeJoin.Miter
        )
        // Top-left to bottom-right path
        val pathA = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.26f)
            lineTo(size.width * 0.34f, size.height * 0.26f)
            lineTo(size.width * 0.66f, size.height * 0.74f)
            lineTo(size.width * 0.88f, size.height * 0.74f)
        }
        // Bottom-left to top-right path
        val pathB = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.74f)
            lineTo(size.width * 0.34f, size.height * 0.74f)
            lineTo(size.width * 0.66f, size.height * 0.26f)
            lineTo(size.width * 0.88f, size.height * 0.26f)
        }
        drawPath(pathA, color = tint, style = stroke)
        drawPath(pathB, color = tint, style = stroke)

        // Arrowheads
        val topArrow = Path().apply {
            moveTo(size.width * 0.76f, size.height * 0.12f)
            lineTo(size.width * 0.92f, size.height * 0.26f)
            lineTo(size.width * 0.76f, size.height * 0.40f)
        }
        val bottomArrow = Path().apply {
            moveTo(size.width * 0.76f, size.height * 0.60f)
            lineTo(size.width * 0.92f, size.height * 0.74f)
            lineTo(size.width * 0.76f, size.height * 0.88f)
        }
        drawPath(topArrow, color = tint, style = stroke)
        drawPath(bottomArrow, color = tint, style = stroke)
    }
}

@Composable
fun CyberRepeatGlyph(
    repeatMode: Int,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = Stroke(
                width = 1.9.dp.toPx(),
                cap = StrokeCap.Square,
                join = StrokeJoin.Miter
            )
            // Top loop segment
            val topPath = Path().apply {
                moveTo(size.width * 0.14f, size.height * 0.48f)
                lineTo(size.width * 0.14f, size.height * 0.26f)
                lineTo(size.width * 0.82f, size.height * 0.26f)
            }
            val topArrow = Path().apply {
                moveTo(size.width * 0.68f, size.height * 0.12f)
                lineTo(size.width * 0.86f, size.height * 0.26f)
                lineTo(size.width * 0.68f, size.height * 0.40f)
            }
            // Bottom loop segment
            val bottomPath = Path().apply {
                moveTo(size.width * 0.86f, size.height * 0.52f)
                lineTo(size.width * 0.86f, size.height * 0.74f)
                lineTo(size.width * 0.18f, size.height * 0.74f)
            }
            val bottomArrow = Path().apply {
                moveTo(size.width * 0.32f, size.height * 0.60f)
                lineTo(size.width * 0.14f, size.height * 0.74f)
                lineTo(size.width * 0.32f, size.height * 0.88f)
            }
            drawPath(topPath, color = tint, style = stroke)
            drawPath(topArrow, color = tint, style = stroke)
            drawPath(bottomPath, color = tint, style = stroke)
            drawPath(bottomArrow, color = tint, style = stroke)
        }
        if (repeatMode == Player.REPEAT_MODE_ONE) {
            Text(
                text = "1",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = tint
            )
        }
    }
}

@Composable
fun CyberChevronDownGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = Stroke(
            width = 2.dp.toPx(),
            cap = StrokeCap.Square,
            join = StrokeJoin.Miter
        )
        val path = Path().apply {
            moveTo(size.width * 0.16f, size.height * 0.32f)
            lineTo(size.width * 0.50f, size.height * 0.70f)
            lineTo(size.width * 0.84f, size.height * 0.32f)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

/**
 * Animated 3-bar audio activity indicator tuned for smooth 120Hz AMOLED displays.
 */
@Composable
fun CyberPlayingEqualizer(
    color: Color,
    isAnimating: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(310, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar3"
    )

    val heights = if (isAnimating) listOf(bar1, bar2, bar3) else listOf(0.4f, 0.75f, 0.55f)

    Canvas(modifier = modifier) {
        val barWidth = size.width * 0.22f
        heights.forEachIndexed { index, fraction ->
            val h = size.height * fraction
            val x = index * (size.width * 0.39f)
            drawRect(
                color = color,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h)
            )
        }
    }
}

@Composable
fun CyberQueueGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val barH = 2.dp.toPx()
        // Three stacked queue bars
        drawRect(
            color = tint,
            topLeft = Offset(0f, size.height * 0.16f),
            size = Size(size.width * 0.92f, barH)
        )
        drawRect(
            color = tint,
            topLeft = Offset(0f, size.height * 0.46f),
            size = Size(size.width * 0.68f, barH)
        )
        drawRect(
            color = tint,
            topLeft = Offset(0f, size.height * 0.76f),
            size = Size(size.width * 0.56f, barH)
        )
        // Small play chevron on bottom-right
        val playPath = Path().apply {
            moveTo(size.width * 0.72f, size.height * 0.62f)
            lineTo(size.width * 0.98f, size.height * 0.79f)
            lineTo(size.width * 0.72f, size.height * 0.96f)
            close()
        }
        drawPath(playPath, color = tint)
    }
}

@Composable
fun CyberMoreVertGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val dotSize = 3.dp.toPx()
        val x = (size.width - dotSize) / 2f
        val positions = listOf(0.16f, 0.44f, 0.72f)
        positions.forEach { yFrac ->
            drawRect(
                color = tint,
                topLeft = Offset(x, size.height * yFrac),
                size = Size(dotSize, dotSize)
            )
        }
    }
}

@Composable
fun CyberCloseGlyph(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = 1.9.dp.toPx()
        val inset = size.minDimension * 0.12f
        drawLine(
            color = tint,
            start = Offset(inset, inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
        drawLine(
            color = tint,
            start = Offset(size.width - inset, inset),
            end = Offset(inset, size.height - inset),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
    }
}
