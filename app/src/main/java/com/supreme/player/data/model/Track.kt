package com.supreme.player.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable
import java.util.Locale

/**
 * Represents a local audio track scanned offline from Android's MediaStore.
 */
@Immutable
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val artUri: Uri?
)

/**
 * Formats a duration in milliseconds into tabular clock notation: `MM:SS` or `H:MM:SS`.
 */
fun Long.formatAsDuration(): String {
    val totalSeconds = (coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
