package com.example.localmusic

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import kotlinx.coroutines.delay

@Stable
class PlayerUiState(private val player: Player) {
    var isPlaying by mutableStateOf(player.isPlaying)
    var currentMediaId by mutableStateOf(player.currentMediaItem?.mediaId)
    var currentIndex by mutableIntStateOf(player.currentMediaItemIndex)
    var queueMediaIds by mutableStateOf(readQueueIds(player))
    var shuffle by mutableStateOf(player.shuffleModeEnabled)
    var repeatMode by mutableIntStateOf(player.repeatMode)
    var position by mutableLongStateOf(player.currentPosition)
    var duration by mutableLongStateOf(player.duration.coerceAtLeast(0L))

    fun sync() {
        position = player.currentPosition.coerceAtLeast(0L)
        duration = player.duration.coerceAtLeast(0L)
        currentIndex = player.currentMediaItemIndex
        currentMediaId = player.currentMediaItem?.mediaId
    }

    fun syncQueue() {
        queueMediaIds = readQueueIds(player)
        currentIndex = player.currentMediaItemIndex
    }

    private fun readQueueIds(p: Player): List<String> =
        (0 until p.mediaItemCount).map { p.getMediaItemAt(it).mediaId }
}

/** Keeps Compose state in sync with the player running in the service. */
@Composable
fun rememberPlayerUiState(player: Player): PlayerUiState {
    val state = remember(player) { PlayerUiState(player) }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state.isPlaying = isPlaying
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                state.currentMediaId = mediaItem?.mediaId
                state.sync()
            }

            override fun onTimelineChanged(timeline: Timeline, reason: Int) {
                state.syncQueue()
                state.sync()
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                state.sync()
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                state.shuffle = shuffleModeEnabled
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                state.repeatMode = repeatMode
            }
        }
        player.addListener(listener)
        state.syncQueue()
        state.sync()
        onDispose { player.removeListener(listener) }
    }

    // Update the seek bar smoothly while music is playing
    LaunchedEffect(player, state.isPlaying) {
        state.sync()
        while (state.isPlaying) {
            delay(250)
            state.sync()
        }
    }
    return state
}
