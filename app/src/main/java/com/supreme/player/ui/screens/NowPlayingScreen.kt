package com.supreme.player.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.supreme.player.data.model.Track
import com.supreme.player.ui.components.CyberArtwork
import com.supreme.player.ui.components.CyberChevronDownGlyph
import com.supreme.player.ui.components.CyberIconButton
import com.supreme.player.ui.components.CyberPlayPauseGlyph
import com.supreme.player.ui.components.CyberPlayingEqualizer
import com.supreme.player.ui.components.CyberQueueGlyph
import com.supreme.player.ui.components.CyberRepeatGlyph
import com.supreme.player.ui.components.CyberSeekBar
import com.supreme.player.ui.components.CyberShuffleGlyph
import com.supreme.player.ui.components.CyberSkipGlyph
import com.supreme.player.ui.components.QueueBottomSheet
import com.supreme.player.ui.theme.CyberBackground
import com.supreme.player.ui.theme.CyberBorder
import com.supreme.player.ui.theme.CyberDivider
import com.supreme.player.ui.theme.CyberOnAccent
import com.supreme.player.ui.theme.CyberSurface
import com.supreme.player.ui.theme.CyberSurfaceElevated
import com.supreme.player.ui.theme.CyberTextPrimary
import com.supreme.player.ui.theme.CyberTextSecondary
import com.supreme.player.ui.theme.CyberYellow
import com.supreme.player.ui.theme.NeonCyan
import com.supreme.player.ui.theme.SamuraiRed
import com.supreme.player.ui.theme.SupremePlayerTheme
import com.supreme.player.ui.theme.SupremeTheme
import java.util.Locale

/**
 * Full-screen Samurai / Kiroshi Now Playing experience featuring hero angular artwork,
 * neon draggable SeekBar with tabular monospace counters, and full transport controls
 * (Shuffle, Previous, Play/Pause, Next, Repeat). Supports swipe-down to dismiss.
 */
@Composable
fun NowPlayingScreen(
    track: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    hasNext: Boolean,
    hasPrevious: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    currentQueueIndex: Int,
    queueSize: Int,
    queue: List<Track>,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    onSeekPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    loadArtwork: suspend (Track, Int) -> Bitmap?,
    modifier: Modifier = Modifier
) {
    var showQueueSheet by remember { mutableStateOf(false) }
    val artwork by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
        value = loadArtwork(track, HERO_ART_SIZE_PX)
    }

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.93f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "artworkScale"
    )

    val accentColor by animateColorAsState(
        targetValue = if (isPlaying) CyberYellow else SamuraiRed,
        animationSpec = tween(250),
        label = "statusAccent"
    )

    var verticalDragSum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { verticalDragSum = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f) {
                            verticalDragSum += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (verticalDragSum > DISMISS_DRAG_THRESHOLD_PX) {
                            onDismiss()
                        }
                        verticalDragSum = 0f
                    },
                    onDragCancel = { verticalDragSum = 0f }
                )
            }
    ) {
        // Subtle AMOLED-safe ambient Kiroshi glow behind the hero artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.34f),
                    radius = size.width * 0.85f
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.045f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.14f),
                    radius = size.width * 0.45f
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar
            NowPlayingTopBar(
                album = track.album,
                isPlaying = isPlaying,
                accentColor = accentColor,
                onDismiss = onDismiss
            )

            // Hero angular cover art with corner brackets
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                HeroArtworkFrame(
                    bitmap = artwork,
                    title = track.title,
                    isPlaying = isPlaying,
                    accentColor = accentColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .padding(horizontal = 6.dp)
                        .scale(artworkScale)
                )
            }

            // Metadata + SeekBar + Transport Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                TrackMetadataBlock(
                    track = track,
                    isPlaying = isPlaying,
                    accentColor = accentColor,
                    currentQueueIndex = currentQueueIndex,
                    queueSize = queueSize
                )

                CyberSeekBar(
                    positionMs = positionMs,
                    durationMs = if (durationMs > 0L) durationMs else track.duration,
                    onSeekTo = onSeekTo,
                    accentColor = CyberYellow
                )

                TransportControlsRow(
                    isPlaying = isPlaying,
                    hasNext = hasNext,
                    hasPrevious = hasPrevious || positionMs > 0L,
                    shuffleEnabled = shuffleEnabled,
                    repeatMode = repeatMode,
                    onToggleShuffle = onToggleShuffle,
                    onSeekPrevious = onSeekPrevious,
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekNext = onSeekNext,
                    onCycleRepeat = onCycleRepeat
                )

                // Footer micro telemetry strip + Queue button
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = CyberDivider, thickness = 1.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeLabel = buildString {
                            append(if (shuffleEnabled) "SHF:ON" else "SHF:OFF")
                            append(" • ")
                            append(
                                when (repeatMode) {
                                    Player.REPEAT_MODE_ALL -> "RPT:ALL"
                                    Player.REPEAT_MODE_ONE -> "RPT:ONE"
                                    else -> "RPT:OFF"
                                }
                            )
                        }
                        Text(
                            text = modeLabel,
                            style = SupremeTheme.technical.bitrate,
                            color = if (shuffleEnabled || repeatMode != Player.REPEAT_MODE_OFF) {
                                NeonCyan
                            } else {
                                CyberTextSecondary
                            }
                        )

                        val upcomingCount = (queue.size - 1).coerceAtLeast(0)
                        Surface(
                            shape = CutCornerShape(6.dp),
                            color = CyberSurface,
                            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.7f)),
                            modifier = Modifier.clickable { showQueueSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                CyberQueueGlyph(
                                    tint = NeonCyan,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = String.format(Locale.US, "COLA [%02d]", upcomingCount),
                                    style = SupremeTheme.technical.bitrate,
                                    color = CyberTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showQueueSheet) {
            QueueBottomSheet(
                queue = queue,
                currentTrack = track,
                isPlaying = isPlaying,
                shuffleEnabled = shuffleEnabled,
                onDismiss = { showQueueSheet = false },
                onPlayQueueItem = { index ->
                    onPlayQueueItem(index)
                },
                onRemoveFromQueue = onRemoveFromQueue,
                loadArtwork = loadArtwork
            )
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    album: String,
    isPlaying: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CyberIconButton(
            onClick = onDismiss,
            size = 40.dp,
            cutSize = 8.dp,
            backgroundColor = CyberSurface,
            borderColor = CyberBorder
        ) {
            CyberChevronDownGlyph(
                tint = CyberTextPrimary,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "NOW PLAYING",
                style = SupremeTheme.technical.bitrate,
                color = CyberTextSecondary
            )
            Text(
                text = album,
                style = MaterialTheme.typography.titleSmall,
                color = CyberTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = CutCornerShape(6.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isPlaying) {
                    CyberPlayingEqualizer(
                        color = accentColor,
                        isAnimating = true,
                        modifier = Modifier.size(width = 10.dp, height = 10.dp)
                    )
                }
                Text(
                    text = if (isPlaying) "LIVE" else "HOLD",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun HeroArtworkFrame(
    bitmap: Bitmap?,
    title: String,
    isPlaying: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        // Kiroshi angular corner brackets framing the artwork
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bracketLen = 18.dp.toPx()
            val stroke = 2.dp.toPx()
            // Top-right bracket
            drawLine(
                color = NeonCyan.copy(alpha = 0.85f),
                start = Offset(size.width - bracketLen, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = stroke
            )
            drawLine(
                color = NeonCyan.copy(alpha = 0.85f),
                start = Offset(size.width, 0f),
                end = Offset(size.width, bracketLen),
                strokeWidth = stroke
            )
            // Bottom-left bracket
            drawLine(
                color = SamuraiRed.copy(alpha = 0.85f),
                start = Offset(0f, size.height - bracketLen),
                end = Offset(0f, size.height),
                strokeWidth = stroke
            )
            drawLine(
                color = SamuraiRed.copy(alpha = 0.85f),
                start = Offset(0f, size.height),
                end = Offset(bracketLen, size.height),
                strokeWidth = stroke
            )
        }

        CyberArtwork(
            bitmap = bitmap,
            title = title,
            cutSize = 18.dp,
            borderColor = accentColor.copy(alpha = if (isPlaying) 0.78f else 0.45f),
            borderWidth = 1.5.dp,
            isHighlighted = isPlaying,
            isHero = true,
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        )
    }
}

@Composable
private fun TrackMetadataBlock(
    track: Track,
    isPlaying: Boolean,
    accentColor: Color,
    currentQueueIndex: Int,
    queueSize: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 4.dp, height = 16.dp)
                        .background(accentColor)
                )
                Text(
                    text = if (isPlaying) "REPRODUCIENDO" else "EN PAUSA",
                    style = SupremeTheme.technical.bitrate,
                    color = accentColor
                )
            }

            if (queueSize > 0) {
                Text(
                    text = String.format(
                        Locale.US,
                        "TRK %02d / %02d",
                        currentQueueIndex + 1,
                        queueSize
                    ),
                    style = SupremeTheme.technical.index,
                    color = NeonCyan
                )
            }
        }

        Text(
            text = track.title,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Black),
            color = CyberTextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = track.artist,
            style = MaterialTheme.typography.titleMedium,
            color = CyberTextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TransportControlsRow(
    isPlaying: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onToggleShuffle: () -> Unit,
    onSeekPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekNext: () -> Unit,
    onCycleRepeat: () -> Unit
) {
    val shuffleColor = if (shuffleEnabled) NeonCyan else CyberTextSecondary
    val repeatColor = when (repeatMode) {
        Player.REPEAT_MODE_ONE -> CyberYellow
        Player.REPEAT_MODE_ALL -> NeonCyan
        else -> CyberTextSecondary
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Shuffle
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CyberIconButton(
                onClick = onToggleShuffle,
                size = 44.dp,
                cutSize = 8.dp,
                backgroundColor = if (shuffleEnabled) CyberSurfaceElevated else Color.Transparent,
                borderColor = if (shuffleEnabled) NeonCyan.copy(alpha = 0.8f) else Color.Transparent
            ) {
                CyberShuffleGlyph(
                    tint = shuffleColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(2.dp)
                    .background(if (shuffleEnabled) NeonCyan else Color.Transparent)
            )
        }

        // Previous
        CyberIconButton(
            onClick = onSeekPrevious,
            size = 52.dp,
            cutSize = 10.dp,
            enabled = hasPrevious,
            backgroundColor = CyberSurface,
            borderColor = CyberBorder
        ) {
            CyberSkipGlyph(
                isNext = false,
                tint = if (hasPrevious) CyberTextPrimary else CyberTextSecondary.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        // Hero Play / Pause
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CutCornerShape(14.dp))
                .background(CyberYellow)
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center
        ) {
            CyberPlayPauseGlyph(
                isPlaying = isPlaying,
                tint = CyberOnAccent,
                modifier = Modifier.size(26.dp)
            )
        }

        // Next
        CyberIconButton(
            onClick = onSeekNext,
            size = 52.dp,
            cutSize = 10.dp,
            enabled = hasNext,
            backgroundColor = CyberSurface,
            borderColor = CyberBorder
        ) {
            CyberSkipGlyph(
                isNext = true,
                tint = if (hasNext) CyberTextPrimary else CyberTextSecondary.copy(alpha = 0.35f),
                modifier = Modifier.size(20.dp)
            )
        }

        // Repeat (OFF -> ALL -> ONE)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val isRepeatActive = repeatMode != Player.REPEAT_MODE_OFF
            CyberIconButton(
                onClick = onCycleRepeat,
                size = 44.dp,
                cutSize = 8.dp,
                backgroundColor = if (isRepeatActive) CyberSurfaceElevated else Color.Transparent,
                borderColor = if (isRepeatActive) repeatColor.copy(alpha = 0.8f) else Color.Transparent
            ) {
                CyberRepeatGlyph(
                    repeatMode = repeatMode,
                    tint = repeatColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(2.dp)
                    .background(if (isRepeatActive) repeatColor else Color.Transparent)
            )
        }
    }
}

private const val HERO_ART_SIZE_PX = 720
private const val DISMISS_DRAG_THRESHOLD_PX = 160f

@Preview(showBackground = true, backgroundColor = 0xFF090A0E, widthDp = 390, heightDp = 844)
@Composable
private fun NowPlayingPreview() {
    SupremePlayerTheme {
        NowPlayingScreen(
            track = Track(
                id = 1L,
                title = "A Like Supreme",
                artist = "SAMURAI",
                album = "Night City Archive",
                duration = 229_000L,
                uri = Uri.EMPTY,
                artUri = null
            ),
            isPlaying = true,
            positionMs = 102_000L,
            durationMs = 229_000L,
            hasNext = true,
            hasPrevious = true,
            shuffleEnabled = true,
            repeatMode = Player.REPEAT_MODE_ALL,
            currentQueueIndex = 2,
            queueSize = 6,
            queue = emptyList(),
            onDismiss = {},
            onTogglePlayPause = {},
            onSeekNext = {},
            onSeekPrevious = {},
            onSeekTo = {},
            onToggleShuffle = {},
            onCycleRepeat = {},
            onPlayQueueItem = {},
            onRemoveFromQueue = {},
            loadArtwork = { _, _ -> null }
        )
    }
}
