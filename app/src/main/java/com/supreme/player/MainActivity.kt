package com.supreme.player

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.supreme.player.ui.screens.LibraryScreen
import com.supreme.player.ui.screens.NowPlayingScreen
import com.supreme.player.ui.theme.SupremePlayerTheme
import com.supreme.player.ui.viewmodel.PlayerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            val playerViewModel: PlayerViewModel = viewModel()
            val uiState by playerViewModel.uiState.collectAsState()
            val queue by playerViewModel.queue.collectAsState()
            var showNowPlaying by rememberSaveable { mutableStateOf(false) }

            val activeTrack = uiState.currentTrack
            val isNowPlayingVisible = showNowPlaying && activeTrack != null

            BackHandler(enabled = isNowPlayingVisible) {
                showNowPlaying = false
            }

            SupremePlayerTheme {
                Box(modifier = Modifier.fillMaxSize()) {
                    LibraryScreen(
                        viewModel = playerViewModel,
                        onOpenNowPlaying = {
                            if (uiState.currentTrack != null) {
                                showNowPlaying = true
                            }
                        }
                    )

                    AnimatedVisibility(
                        visible = isNowPlayingVisible,
                        enter = slideInVertically(
                            animationSpec = tween(durationMillis = 340, easing = FastOutSlowInEasing),
                            initialOffsetY = { fullHeight -> fullHeight }
                        ) + fadeIn(animationSpec = tween(durationMillis = 220)),
                        exit = slideOutVertically(
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                            targetOffsetY = { fullHeight -> fullHeight }
                        ) + fadeOut(animationSpec = tween(durationMillis = 180))
                    ) {
                        activeTrack?.let { track ->
                            NowPlayingScreen(
                                track = track,
                                isPlaying = uiState.isPlaying,
                                positionMs = uiState.positionMs,
                                durationMs = uiState.durationMs,
                                hasNext = uiState.hasNext,
                                hasPrevious = uiState.hasPrevious,
                                shuffleEnabled = uiState.shuffleEnabled,
                                repeatMode = uiState.repeatMode,
                                currentQueueIndex = uiState.currentQueueIndex,
                                queueSize = uiState.queueSize,
                                queue = queue,
                                onDismiss = { showNowPlaying = false },
                                onTogglePlayPause = playerViewModel::togglePlayPause,
                                onSeekNext = playerViewModel::seekToNext,
                                onSeekPrevious = playerViewModel::seekToPrevious,
                                onSeekTo = playerViewModel::seekTo,
                                onToggleShuffle = playerViewModel::toggleShuffle,
                                onCycleRepeat = playerViewModel::cycleRepeatMode,
                                onPlayQueueItem = playerViewModel::playQueueItem,
                                onRemoveFromQueue = playerViewModel::removeFromQueue,
                                loadArtwork = playerViewModel::loadAlbumArt
                            )
                        }
                    }
                }
            }
        }
    }
}
