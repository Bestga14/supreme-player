package com.supreme.player.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supreme.player.data.model.Track
import com.supreme.player.data.model.formatAsDuration
import com.supreme.player.ui.theme.CyberBorder
import com.supreme.player.ui.theme.CyberOnAccent
import com.supreme.player.ui.theme.CyberSurface
import com.supreme.player.ui.theme.CyberTextPrimary
import com.supreme.player.ui.theme.CyberTextSecondary
import com.supreme.player.ui.theme.CyberYellow
import com.supreme.player.ui.theme.NeonCyan
import com.supreme.player.ui.theme.SupremeTheme

/**
 * Floating Samurai / Kiroshi mini-player docked at the bottom of LibraryScreen.
 * Features a full-width top neon progress bar with a subtle unplayed backdrop,
 * angular cover art, live equalizer, and direct Play/Pause trigger.
 * Tapping the card opens NowPlayingScreen.
 */
@Composable
fun MiniPlayer(
    track: Track,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onClick: () -> Unit,
    loadArtwork: suspend (Track) -> Bitmap?,
    modifier: Modifier = Modifier
) {
    val artwork by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
        value = loadArtwork(track)
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val borderColor = if (isPlaying) CyberYellow.copy(alpha = 0.72f) else CyberBorder

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = CutCornerShape(12.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top neon progress bar with visible subtle unplayed backdrop
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
            ) {
                // Subtle unplayed background track
                drawRect(
                    color = Color(0xFF2B3144),
                    topLeft = Offset.Zero,
                    size = size
                )

                val playedW = size.width * progress
                if (playedW > 0f) {
                    drawRect(
                        color = CyberYellow,
                        topLeft = Offset.Zero,
                        size = Size(playedW, size.height)
                    )
                    // Bright Kiroshi tip accent on the leading edge
                    val tipW = 6.dp.toPx().coerceAtMost(playedW)
                    drawRect(
                        color = NeonCyan,
                        topLeft = Offset((playedW - tipW).coerceAtLeast(0f), 0f),
                        size = Size(tipW, size.height)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CyberArtwork(
                    bitmap = artwork,
                    title = track.title,
                    cutSize = 8.dp,
                    borderColor = if (isPlaying) CyberYellow else CyberBorder,
                    isHighlighted = isPlaying,
                    modifier = Modifier.size(46.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isPlaying) {
                            CyberPlayingEqualizer(
                                color = CyberYellow,
                                isAnimating = true,
                                modifier = Modifier.size(width = 11.dp, height = 11.dp)
                            )
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CyberTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = CyberTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "•",
                            style = SupremeTheme.technical.bitrate,
                            color = CyberBorder
                        )
                        Text(
                            text = positionMs.formatAsDuration(),
                            style = SupremeTheme.technical.bitrate,
                            color = NeonCyan
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CutCornerShape(8.dp))
                        .background(CyberYellow)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    CyberPlayPauseGlyph(
                        isPlaying = isPlaying,
                        tint = CyberOnAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
