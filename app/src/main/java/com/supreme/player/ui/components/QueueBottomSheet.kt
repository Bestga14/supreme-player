package com.supreme.player.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supreme.player.data.model.Track
import com.supreme.player.data.model.formatAsDuration
import com.supreme.player.ui.theme.CyberBorder
import com.supreme.player.ui.theme.CyberDivider
import com.supreme.player.ui.theme.CyberSurface
import com.supreme.player.ui.theme.CyberSurfaceElevated
import com.supreme.player.ui.theme.CyberTextPrimary
import com.supreme.player.ui.theme.CyberTextSecondary
import com.supreme.player.ui.theme.CyberYellow
import com.supreme.player.ui.theme.NeonCyan
import com.supreme.player.ui.theme.SamuraiRed
import com.supreme.player.ui.theme.SupremeTheme
import java.util.Locale

/**
 * Samurai / Cyberpunk ModalBottomSheet displaying the real Media3 playback queue
 * (`SONANDO AHORA` + `SIGUIENTE EN LA COLA`), reflecting active Shuffle order.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    queue: List<Track>,
    currentTrack: Track?,
    isPlaying: Boolean,
    shuffleEnabled: Boolean,
    onDismiss: () -> Unit,
    onPlayQueueItem: (queueIndex: Int) -> Unit,
    onRemoveFromQueue: (queueIndex: Int) -> Unit,
    loadArtwork: suspend (Track, Int) -> Bitmap?
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowPlayingTrack = currentTrack ?: queue.firstOrNull()
    val upcomingTracks = if (queue.size > 1) queue.drop(1) else emptyList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CyberSurface,
        contentColor = CyberTextPrimary,
        shape = CutCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .size(width = 44.dp, height = 3.dp)
                    .background(CyberYellow)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.78f)
                .navigationBarsPadding()
        ) {
            // Sheet header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = 22.dp)
                            .background(SamuraiRed)
                    )
                    Text(
                        text = "COLA DE REPRODUCCIÓN",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = CyberTextPrimary
                    )
                }

                Surface(
                    shape = CutCornerShape(4.dp),
                    color = CyberSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (shuffleEnabled) NeonCyan.copy(alpha = 0.8f) else CyberBorder
                    )
                ) {
                    Text(
                        text = if (shuffleEnabled) "SHUFFLE" else String.format(
                            Locale.US,
                            "%02d TRK",
                            queue.size
                        ),
                        style = SupremeTheme.technical.bitrate,
                        color = if (shuffleEnabled) NeonCyan else CyberYellow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = CyberYellow.copy(alpha = 0.55f), thickness = 1.dp)

            // SONANDO AHORA
            nowPlayingTrack?.let { active ->
                QueueSectionHeader(
                    tag = "[NOW]",
                    title = "SONANDO AHORA",
                    accentColor = CyberYellow,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
                )

                QueueNowPlayingRow(
                    track = active,
                    isPlaying = isPlaying,
                    loadArtwork = loadArtwork,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // SIGUIENTE EN LA COLA
            QueueSectionHeader(
                tag = "[NEXT]",
                title = "SIGUIENTE EN LA COLA (${upcomingTracks.size})",
                accentColor = if (shuffleEnabled) NeonCyan else SamuraiRed,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )

            HorizontalDivider(color = CyberDivider, thickness = 1.dp)

            if (upcomingTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "FIN DE LA COLA // AGREGA PISTAS DESDE LA BIBLIOTECA",
                        style = SupremeTheme.technical.bitrate,
                        color = CyberTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    itemsIndexed(
                        items = upcomingTracks,
                        key = { idx, track -> "${idx}_${track.id}" }
                    ) { upcomingIdx, track ->
                        // Index inside the full `queue` list (index 0 is `SONANDO AHORA`).
                        val fullQueueIndex = upcomingIdx + 1
                        QueueUpcomingRow(
                            position = upcomingIdx + 1,
                            track = track,
                            onPlay = { onPlayQueueItem(fullQueueIndex) },
                            onRemove = { onRemoveFromQueue(fullQueueIndex) },
                            loadArtwork = loadArtwork
                        )
                        HorizontalDivider(
                            color = CyberDivider,
                            thickness = 1.dp,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueSectionHeader(
    tag: String,
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = tag,
            style = SupremeTheme.technical.index,
            color = accentColor
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = CyberTextSecondary
        )
    }
}

@Composable
private fun QueueNowPlayingRow(
    track: Track,
    isPlaying: Boolean,
    loadArtwork: suspend (Track, Int) -> Bitmap?,
    modifier: Modifier = Modifier
) {
    val artwork by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
        value = loadArtwork(track, 160)
    }

    Surface(
        modifier = modifier,
        shape = CutCornerShape(10.dp),
        color = CyberSurfaceElevated,
        border = BorderStroke(1.dp, CyberYellow.copy(alpha = 0.7f))
    ) {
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
                borderColor = CyberYellow,
                isHighlighted = true,
                modifier = Modifier.size(44.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CyberYellow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPlaying) {
                CyberPlayingEqualizer(
                    color = CyberYellow,
                    isAnimating = true,
                    modifier = Modifier.size(width = 14.dp, height = 14.dp)
                )
            } else {
                Text(
                    text = "HOLD",
                    style = SupremeTheme.technical.bitrate,
                    color = SamuraiRed
                )
            }
        }
    }
}

@Composable
private fun QueueUpcomingRow(
    position: Int,
    track: Track,
    onPlay: () -> Unit,
    onRemove: () -> Unit,
    loadArtwork: suspend (Track, Int) -> Bitmap?
) {
    val artwork by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
        value = loadArtwork(track, 160)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onPlay)
            .padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = String.format(Locale.US, "%02d", position),
            style = SupremeTheme.technical.index,
            color = CyberTextSecondary,
            modifier = Modifier.width(22.dp)
        )

        CyberArtwork(
            bitmap = artwork,
            title = track.title,
            cutSize = 6.dp,
            borderColor = CyberBorder,
            modifier = Modifier.size(40.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = CyberTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${track.artist}  •  ${track.duration.formatAsDuration()}",
                style = SupremeTheme.technical.bitrate,
                color = CyberTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CutCornerShape(6.dp))
                .background(CyberSurfaceElevated)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center
        ) {
            CyberCloseGlyph(
                tint = SamuraiRed,
                modifier = Modifier.size(12.dp)
            )
        }
    }
}
