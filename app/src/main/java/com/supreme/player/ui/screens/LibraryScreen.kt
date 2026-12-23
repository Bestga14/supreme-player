package com.supreme.player.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.supreme.player.data.model.Track
import com.supreme.player.data.model.formatAsDuration
import com.supreme.player.ui.components.CyberArtwork
import com.supreme.player.ui.components.CyberMoreVertGlyph
import com.supreme.player.ui.components.CyberPlayingEqualizer
import com.supreme.player.ui.components.MiniPlayer
import kotlinx.coroutines.launch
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
import com.supreme.player.ui.viewmodel.PlayerViewModel
import java.util.Locale

private fun requiredAudioPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

private fun requiredPermissionLabel(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        "READ_MEDIA_AUDIO"
    } else {
        "READ_EXTERNAL_STORAGE"
    }

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}

@Composable
fun LibraryScreen(
    viewModel: PlayerViewModel,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permission = remember { requiredAudioPermission() }
    val uiState by viewModel.uiState.collectAsState()

    var hasPermission by remember { mutableStateOf(context.hasPermission(permission)) }
    var permissionRequestedOnce by rememberSaveable { mutableStateOf(false) }
    var isPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRequestedOnce = true
        hasPermission = granted
        if (granted) {
            isPermanentlyDenied = false
            viewModel.loadTracks()
        } else {
            val activity = context.findActivity()
            isPermanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }
    }

    // Re-check permission whenever returning to the app (e.g. from Settings).
    DisposableEffect(lifecycleOwner, permission) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val grantedNow = context.hasPermission(permission)
                if (grantedNow && !hasPermission) {
                    hasPermission = true
                    isPermanentlyDenied = false
                    viewModel.loadTracks()
                } else if (!grantedNow && hasPermission) {
                    hasPermission = false
                    viewModel.clearTracks()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Initial permission prompt or initial offline scan.
    LaunchedEffect(Unit) {
        if (hasPermission) {
            if (uiState.tracks.isEmpty()) {
                viewModel.loadTracks()
            }
        } else if (!permissionRequestedOnce) {
            permissionRequestedOnce = true
            permissionLauncher.launch(permission)
        }
    }

    val filteredTracks = remember(uiState.tracks, searchQuery) {
        val query = searchQuery.trim()
        if (query.isEmpty()) {
            uiState.tracks
        } else {
            uiState.tracks.filter { track ->
                track.title.contains(query, ignoreCase = true) ||
                    track.artist.contains(query, ignoreCase = true) ||
                    track.album.contains(query, ignoreCase = true)
            }
        }
    }

    LibraryContent(
        hasPermission = hasPermission,
        isPermanentlyDenied = isPermanentlyDenied,
        permissionName = requiredPermissionLabel(),
        isLoading = uiState.isScanning,
        totalTrackCount = uiState.tracks.size,
        tracks = filteredTracks,
        searchQuery = searchQuery,
        currentTrack = uiState.currentTrack,
        isPlaying = uiState.isPlaying,
        positionMs = uiState.positionMs,
        durationMs = uiState.durationMs,
        playbackError = uiState.playbackError,
        onSearchQueryChange = { searchQuery = it },
        onTrackClick = { track ->
            val queue = if (searchQuery.isBlank()) uiState.tracks else filteredTracks
            viewModel.playTrack(track = track, queue = queue)
        },
        onAddToQueueNext = { track ->
            viewModel.addToQueueNext(track)
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = "EN COLA // ${track.title}",
                    duration = SnackbarDuration.Short
                )
            }
        },
        snackbarHostState = snackbarHostState,
        onTogglePlayPause = viewModel::togglePlayPause,
        onOpenNowPlaying = onOpenNowPlaying,
        onDismissError = viewModel::clearError,
        onRescan = {
            if (hasPermission) {
                viewModel.loadTracks(clearArtworkCache = true)
            }
        },
        onRequestPermission = {
            if (isPermanentlyDenied) {
                context.openAppSettings()
            } else {
                permissionLauncher.launch(permission)
            }
        },
        loadArtwork = { track -> viewModel.loadAlbumArt(track) },
        modifier = modifier
    )
}

@Composable
private fun LibraryContent(
    hasPermission: Boolean,
    isPermanentlyDenied: Boolean,
    permissionName: String,
    isLoading: Boolean,
    totalTrackCount: Int,
    tracks: List<Track>,
    searchQuery: String,
    currentTrack: Track?,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    playbackError: String?,
    onSearchQueryChange: (String) -> Unit,
    onTrackClick: (Track) -> Unit,
    onAddToQueueNext: (Track) -> Unit,
    snackbarHostState: SnackbarHostState,
    onTogglePlayPause: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onDismissError: () -> Unit,
    onRescan: () -> Unit,
    onRequestPermission: () -> Unit,
    loadArtwork: suspend (Track) -> Bitmap?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            LibraryHeader(
                hasPermission = hasPermission,
                isLoading = isLoading,
                trackCount = totalTrackCount,
                onRescan = onRescan,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )

            AnimatedVisibility(visible = playbackError != null) {
                playbackError?.let { error ->
                    ErrorBanner(
                        message = error,
                        onDismiss = onDismissError,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp)
                    )
                }
            }

            when {
                !hasPermission -> {
                    PermissionRequiredState(
                        permissionName = permissionName,
                        isPermanentlyDenied = isPermanentlyDenied,
                        onActionClick = onRequestPermission,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                }

                isLoading -> {
                    ScanningState(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    )
                }

                totalTrackCount == 0 -> {
                    EmptyLibraryState(
                        onRescan = onRescan,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                }

                else -> {
                    SearchBar(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "[LOCAL]",
                                style = SupremeTheme.technical.index,
                                color = SamuraiRed
                            )
                            Text(
                                text = if (searchQuery.isBlank()) {
                                    "BIBLIOTECA OFFLINE"
                                } else {
                                    "FILTRO: ${tracks.size} / $totalTrackCount"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = CyberTextPrimary
                            )
                        }
                        Text(
                            text = "DUR",
                            style = SupremeTheme.technical.bitrate,
                            color = CyberTextSecondary
                        )
                    }

                    HorizontalDivider(color = CyberDivider, thickness = 1.dp)

                    if (tracks.isEmpty()) {
                        NoSearchMatchState(
                            query = searchQuery,
                            onClearQuery = { onSearchQueryChange("") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(
                                bottom = if (currentTrack != null) 96.dp else 16.dp
                            )
                        ) {
                            itemsIndexed(
                                items = tracks,
                                key = { _, track -> track.id }
                            ) { index, track ->
                                val isCurrent = track.id == currentTrack?.id
                                TrackRow(
                                    index = index + 1,
                                    track = track,
                                    isCurrent = isCurrent,
                                    isPlaying = isCurrent && isPlaying,
                                    onClick = { onTrackClick(track) },
                                    onAddToQueueNext = { onAddToQueueNext(track) },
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

        // Cyberpunk Snackbar feedback above MiniPlayer
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    bottom = if (hasPermission && currentTrack != null) 92.dp else 16.dp
                )
        ) { snackbarData ->
            Surface(
                shape = CutCornerShape(8.dp),
                color = CyberSurface,
                border = BorderStroke(1.dp, CyberYellow),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 16.dp)
                            .background(NeonCyan)
                    )
                    Text(
                        text = snackbarData.visuals.message,
                        style = SupremeTheme.technical.bitrate,
                        color = CyberYellow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Floating MiniPlayer docked above navigation bar
        AnimatedVisibility(
            visible = hasPermission && currentTrack != null,
            enter = slideInVertically(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffsetY = { it }
            ) + fadeIn(animationSpec = tween(220)),
            exit = slideOutVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetY = { it }
            ) + fadeOut(animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            currentTrack?.let { track ->
                MiniPlayer(
                    track = track,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = if (durationMs > 0L) durationMs else track.duration,
                    onTogglePlayPause = onTogglePlayPause,
                    onClick = onOpenNowPlaying,
                    loadArtwork = loadArtwork
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onDismiss),
        shape = CutCornerShape(8.dp),
        color = CyberSurface,
        border = BorderStroke(1.dp, SamuraiRed)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ERR // $message",
                style = SupremeTheme.technical.bitrate,
                color = SamuraiRed,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "×",
                style = MaterialTheme.typography.labelLarge,
                color = CyberTextSecondary
            )
        }
    }
}

@Composable
private fun LibraryHeader(
    hasPermission: Boolean,
    isLoading: Boolean,
    trackCount: Int,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
                        .size(width = 4.dp, height = 28.dp)
                        .background(SamuraiRed)
                )
                Text(
                    text = "SUPREME",
                    style = MaterialTheme.typography.displayLarge,
                    color = CyberTextPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasPermission) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CutCornerShape(6.dp))
                            .background(CyberSurface)
                            .border(1.dp, CyberBorder, CutCornerShape(6.dp))
                            .clickable(enabled = !isLoading, onClick = onRescan),
                        contentAlignment = Alignment.Center
                    ) {
                        RescanIcon(
                            tint = if (isLoading) CyberTextSecondary else NeonCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Surface(
                    shape = CutCornerShape(6.dp),
                    color = CyberSurface,
                    border = BorderStroke(
                        1.dp,
                        if (hasPermission) CyberYellow else SamuraiRed
                    )
                ) {
                    val badgeText = when {
                        !hasPermission -> "LOCKED"
                        isLoading -> "SCAN"
                        else -> String.format(Locale.US, "%02d TRK", trackCount)
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (hasPermission) CyberYellow else SamuraiRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "SAMURAI EDITION // MEDIA3",
                style = MaterialTheme.typography.labelMedium,
                color = CyberTextSecondary
            )
            Text(
                text = "OFFLINE",
                style = SupremeTheme.technical.bitrate,
                color = NeonCyan
            )
        }

        HorizontalDivider(color = CyberYellow.copy(alpha = 0.6f), thickness = 1.dp)
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val shape = CutCornerShape(8.dp)

    Surface(
        modifier = modifier,
        shape = shape,
        color = CyberSurface,
        border = BorderStroke(1.dp, if (isFocused) CyberYellow else CyberBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SearchIcon(
                tint = if (isFocused) CyberYellow else NeonCyan,
                modifier = Modifier.size(16.dp)
            )

            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = "BUSCAR POR TÍTULO O ARTISTA...",
                        style = MaterialTheme.typography.labelMedium,
                        color = CyberTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = CyberTextPrimary,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(CyberYellow),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                )
            }

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CutCornerShape(4.dp))
                        .background(CyberSurfaceElevated)
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "×",
                        style = MaterialTheme.typography.labelLarge,
                        color = SamuraiRed
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackRow(
    index: Int,
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onAddToQueueNext: () -> Unit,
    loadArtwork: suspend (Track) -> Bitmap?
) {
    val artwork by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
        value = loadArtwork(track)
    }
    var menuExpanded by remember { mutableStateOf(false) }

    val rowBackground = if (isCurrent) CyberSurface else Color.Transparent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBackground)
            .clickable(onClick = onClick)
    ) {
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(3.dp)
                    .height(48.dp)
                    .background(if (isPlaying) CyberYellow else SamuraiRed)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.width(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isPlaying) {
                    CyberPlayingEqualizer(
                        color = CyberYellow,
                        isAnimating = true,
                        modifier = Modifier.size(width = 14.dp, height = 14.dp)
                    )
                } else {
                    Text(
                        text = String.format(Locale.US, "%02d", index),
                        style = SupremeTheme.technical.index,
                        color = if (isCurrent) CyberYellow else CyberTextSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            CyberArtwork(
                bitmap = artwork,
                title = track.title,
                cutSize = 8.dp,
                borderColor = if (isCurrent) CyberYellow else CyberBorder,
                isHighlighted = isCurrent,
                modifier = Modifier.size(48.dp)
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) CyberYellow else CyberTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.artist}  //  ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = CyberTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = track.duration.formatAsDuration(),
                style = SupremeTheme.technical.duration,
                color = if (isCurrent) NeonCyan else CyberTextSecondary
            )

            Box {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CutCornerShape(6.dp))
                        .clickable { menuExpanded = true },
                    contentAlignment = Alignment.Center
                ) {
                    CyberMoreVertGlyph(
                        tint = if (menuExpanded) CyberYellow else CyberTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = CyberSurface,
                    shape = CutCornerShape(8.dp),
                    border = BorderStroke(1.dp, CyberBorder)
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "+  AGREGAR A LA COLA",
                                style = MaterialTheme.typography.labelMedium,
                                color = CyberYellow
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onAddToQueueNext()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScanningState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CutCornerShape(12.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, CyberBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "[SCANNING]",
                    style = SupremeTheme.technical.index,
                    color = NeonCyan
                )
                Text(
                    text = "INDEXANDO ARCHIVO LOCAL",
                    style = MaterialTheme.typography.titleLarge,
                    color = CyberTextPrimary,
                    textAlign = TextAlign.Center
                )
                LinearProgressIndicator(
                    color = CyberYellow,
                    trackColor = CyberDivider,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
                Text(
                    text = "ESCANEANDO MEDIASTORE & MUSIC/...",
                    style = SupremeTheme.technical.bitrate,
                    color = CyberTextSecondary
                )
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    onRescan: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CutCornerShape(14.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, CyberBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SignalLostGraphic(modifier = Modifier.size(width = 140.dp, height = 56.dp))

                Surface(
                    shape = CutCornerShape(4.dp),
                    color = CyberSurfaceElevated,
                    border = BorderStroke(1.dp, SamuraiRed.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = "NO SIGNAL // 0 PISTAS",
                        style = MaterialTheme.typography.labelMedium,
                        color = SamuraiRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "ARCHIVO VACÍO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CyberTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "No se encontraron canciones locales en este dispositivo. Copia archivos .mp3, .flac, .m4a o .wav en la carpeta Music/ del emulador y vuelve a escanear.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary,
                    textAlign = TextAlign.Center
                )

                HorizontalDivider(color = CyberDivider, thickness = 1.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SOURCE: MEDIASTORE",
                        style = SupremeTheme.technical.bitrate,
                        color = CyberTextSecondary
                    )
                    Text(
                        text = "STATUS: STANDBY",
                        style = SupremeTheme.technical.bitrate,
                        color = NeonCyan
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onRescan,
                    shape = CutCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberYellow,
                        contentColor = CyberOnAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "▸ REESCANEAR DISPOSITIVO",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionRequiredState(
    permissionName: String,
    isPermanentlyDenied: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CutCornerShape(14.dp),
            color = CyberSurface,
            border = BorderStroke(1.dp, SamuraiRed.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CutCornerShape(4.dp),
                    color = CyberSurfaceElevated,
                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = permissionName,
                        style = SupremeTheme.technical.bitrate,
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = "ACCESO REQUERIDO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CyberTextPrimary,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isPermanentlyDenied) {
                        "El permiso de lectura de audio fue denegado permanentemente. Habilítalo en Ajustes del sistema para escanear tu música offline."
                    } else {
                        "SUPREME Player funciona 100% offline. Permite leer los archivos de audio locales para indexar tus canciones desde MediaStore."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CyberTextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                Button(
                    onClick = onActionClick,
                    shape = CutCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CyberYellow,
                        contentColor = CyberOnAccent
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isPermanentlyDenied) {
                            "▸ ABRIR AJUSTES"
                        } else {
                            "▸ CONCEDER ACCESO"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun NoSearchMatchState(
    query: String,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "SIN COINCIDENCIAS",
            style = MaterialTheme.typography.titleLarge,
            color = CyberTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "\"$query\"",
            style = SupremeTheme.technical.duration,
            color = SamuraiRed
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onClearQuery,
            shape = CutCornerShape(8.dp),
            border = BorderStroke(1.dp, NeonCyan),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
        ) {
            Text(
                text = "LIMPIAR FILTRO",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun SignalLostGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val barHeights = listOf(0.22f, 0.45f, 0.85f, 0.35f, 0.14f, 0.65f, 0.95f, 0.30f, 0.52f, 0.18f, 0.40f)
        val count = barHeights.size
        val gap = 6.dp.toPx()
        val barWidth = (size.width - gap * (count - 1)) / count
        val midY = size.height / 2f

        barHeights.forEachIndexed { i, fraction ->
            val h = size.height * fraction
            val x = i * (barWidth + gap)
            val color = when {
                i == 2 || i == 6 -> SamuraiRed
                i == 5 -> CyberYellow
                i % 3 == 0 -> NeonCyan.copy(alpha = 0.65f)
                else -> CyberBorder
            }
            drawRect(
                color = color,
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barWidth, h)
            )
        }

        drawLine(
            color = CyberBackground,
            start = Offset(0f, size.height * 0.62f),
            end = Offset(size.width, size.height * 0.38f),
            strokeWidth = 3.dp.toPx()
        )
    }
}

@Composable
private fun SearchIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension * 0.34f
        val center = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(width = stroke)
        )
        drawLine(
            color = tint,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(size.width * 0.92f, size.height * 0.92f),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
    }
}

@Composable
private fun RescanIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val inset = size.minDimension * 0.14f
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            style = Stroke(width = stroke, cap = StrokeCap.Square)
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.62f, size.height * 0.12f),
            end = Offset(size.width * 0.86f, size.height * 0.24f),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
        drawLine(
            color = tint,
            start = Offset(size.width * 0.86f, size.height * 0.24f),
            end = Offset(size.width * 0.72f, size.height * 0.42f),
            strokeWidth = stroke,
            cap = StrokeCap.Square
        )
    }
}

private val PreviewTracks = listOf(
    Track(1L, "Chippin' In", "SAMURAI", "Night City Archive", 214_000L, Uri.EMPTY, null),
    Track(2L, "Never Fade Away", "SAMURAI", "Refused Sessions", 238_000L, Uri.EMPTY, null),
    Track(3L, "A Like Supreme", "SAMURAI", "Chrome Hits Vol. 1", 229_000L, Uri.EMPTY, null),
    Track(4L, "The Ballad of Buck Ravers", "SAMURAI", "Night City Archive", 268_000L, Uri.EMPTY, null)
)

@Preview(showBackground = true, backgroundColor = 0xFF090A0E, widthDp = 390, heightDp = 844)
@Composable
private fun LibraryPopulatedPreview() {
    SupremePlayerTheme {
        LibraryContent(
            hasPermission = true,
            isPermanentlyDenied = false,
            permissionName = "READ_MEDIA_AUDIO",
            isLoading = false,
            totalTrackCount = PreviewTracks.size,
            tracks = PreviewTracks,
            searchQuery = "",
            currentTrack = PreviewTracks[2],
            isPlaying = true,
            positionMs = 82_000L,
            durationMs = 229_000L,
            playbackError = null,
            onSearchQueryChange = {},
            onTrackClick = {},
            onAddToQueueNext = {},
            snackbarHostState = remember { SnackbarHostState() },
            onTogglePlayPause = {},
            onOpenNowPlaying = {},
            onDismissError = {},
            onRescan = {},
            onRequestPermission = {},
            loadArtwork = { null }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF090A0E, widthDp = 390, heightDp = 844)
@Composable
private fun LibraryEmptyPreview() {
    SupremePlayerTheme {
        LibraryContent(
            hasPermission = true,
            isPermanentlyDenied = false,
            permissionName = "READ_MEDIA_AUDIO",
            isLoading = false,
            totalTrackCount = 0,
            tracks = emptyList(),
            searchQuery = "",
            currentTrack = null,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            playbackError = null,
            onSearchQueryChange = {},
            onTrackClick = {},
            onAddToQueueNext = {},
            snackbarHostState = remember { SnackbarHostState() },
            onTogglePlayPause = {},
            onOpenNowPlaying = {},
            onDismissError = {},
            onRescan = {},
            onRequestPermission = {},
            loadArtwork = { null }
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF090A0E, widthDp = 390, heightDp = 844)
@Composable
private fun LibraryPermissionPreview() {
    SupremePlayerTheme {
        LibraryContent(
            hasPermission = false,
            isPermanentlyDenied = false,
            permissionName = "READ_MEDIA_AUDIO",
            isLoading = false,
            totalTrackCount = 0,
            tracks = emptyList(),
            searchQuery = "",
            currentTrack = null,
            isPlaying = false,
            positionMs = 0L,
            durationMs = 0L,
            playbackError = null,
            onSearchQueryChange = {},
            onTrackClick = {},
            onAddToQueueNext = {},
            snackbarHostState = remember { SnackbarHostState() },
            onTogglePlayPause = {},
            onOpenNowPlaying = {},
            onDismissError = {},
            onRescan = {},
            onRequestPermission = {},
            loadArtwork = { null }
        )
    }
}
