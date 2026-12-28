package com.bootscreen.hidaya.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.bootscreen.hidaya.domain.model.AudioPlaybackState
import com.bootscreen.hidaya.domain.model.AudioRepeatMode
import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Application-scoped Media3 controller managing Quran playlist playback, speed, repeat, and sleep timer.
 */
@Singleton
class QuranAudioController @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val controllerMutex = Mutex()
    private var mediaController: MediaController? = null
    private var activeTracks: List<ReciterTrack> = emptyList()
    private var positionTickerJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _playbackState = MutableStateFlow(AudioPlaybackState())

    /** Observable state for mini player, full player, and Reciter screen indicators. */
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    /** Plays [surahId] from [tracks] for [reciter], using local MP3 files whenever available. */
    fun playSurah(
        reciter: ReciterInfo,
        tracks: List<ReciterTrack>,
        surahId: Int,
    ) {
        val playableTracks = tracks.filter { track ->
            track.audioUrl.isNotBlank() ||
                (!track.localFilePath.isNullOrBlank() && File(track.localFilePath).exists())
        }
        if (playableTracks.isEmpty()) {
            _playbackState.update {
                it.copy(
                    reciter = reciter,
                    currentSurahId = surahId,
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "No audio stream is available for ${reciter.name}.",
                )
            }
            return
        }
        val targetIndex = playableTracks.indexOfFirst { it.surahId == surahId }
        if (targetIndex < 0) {
            _playbackState.update {
                it.copy(
                    reciter = reciter,
                    currentSurahId = surahId,
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Surah $surahId is not available for ${reciter.name}.",
                )
            }
            return
        }

        val targetTrack = playableTracks[targetIndex]
        activeTracks = playableTracks
        _playbackState.update {
            it.copy(
                reciter = reciter,
                currentSurahId = targetTrack.surahId,
                surahNameEnglish = targetTrack.surahNameEnglish,
                surahNameArabic = targetTrack.surahNameArabic,
                isBuffering = true,
                errorMessage = null,
            )
        }

        scope.launch {
            runCatching {
                val mediaItems = withContext(Dispatchers.IO) {
                    playableTracks.map { track ->
                        val uri = if (!track.localFilePath.isNullOrBlank() && File(track.localFilePath).exists()) {
                            Uri.fromFile(File(track.localFilePath))
                        } else {
                            Uri.parse(track.audioUrl)
                        }
                        MediaItem.Builder()
                            .setMediaId(track.trackKey)
                            .setUri(uri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(track.surahNameEnglish)
                                    .setSubtitle(track.surahNameArabic)
                                    .setArtist(reciter.name)
                                    .setAlbumTitle("Hidaya")
                                    .build(),
                            )
                            .build()
                    }
                }
                val controller = ensureController()

                controller.setMediaItems(mediaItems, targetIndex, 0L)
                controller.prepare()
                controller.play()
                syncControllerState(controller)
            }.onFailure { error ->
                _playbackState.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorMessage = error.localizedMessage?.takeIf { m -> m.isNotBlank() }
                            ?: "Unable to start audio playback. Please try again.",
                    )
                }
            }
        }
    }

    fun togglePlayPause() {
        val controller = mediaController
        if (controller == null) {
            val state = _playbackState.value
            val reciter = state.reciter
            val surahId = state.currentSurahId
            if (reciter != null && surahId != null && activeTracks.isNotEmpty()) {
                playSurah(reciter, activeTracks, surahId)
            }
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_IDLE || controller.mediaItemCount == 0) {
                val state = _playbackState.value
                val reciter = state.reciter
                val surahId = state.currentSurahId
                if (reciter != null && surahId != null && activeTracks.isNotEmpty()) {
                    playSurah(reciter, activeTracks, surahId)
                    return
                }
            }
            controller.prepare()
            controller.play()
        }
        syncControllerState(controller)
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        syncControllerState(controller)
    }

    fun stopPlayback() {
        sleepTimerJob?.cancel()
        stopPositionTicker()
        runCatching {
            mediaController?.stop()
            mediaController?.clearMediaItems()
        }
        activeTracks = emptyList()
        val current = _playbackState.value
        _playbackState.value = AudioPlaybackState(
            playbackSpeed = current.playbackSpeed,
            repeatMode = current.repeatMode,
        )
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
            syncControllerState(controller)
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3_000L || !controller.hasPreviousMediaItem()) {
            controller.seekTo(0L)
        } else {
            controller.seekToPreviousMediaItem()
        }
        syncControllerState(controller)
    }

    fun cyclePlaybackSpeed() {
        val nextSpeed = when (_playbackState.value.playbackSpeed) {
            0.75f -> 1.0f
            1.0f -> 1.25f
            1.25f -> 1.5f
            else -> 0.75f
        }
        _playbackState.update { it.copy(playbackSpeed = nextSpeed) }
        mediaController?.setPlaybackSpeed(nextSpeed)
    }

    fun cycleRepeatMode() {
        val nextMode = when (_playbackState.value.repeatMode) {
            AudioRepeatMode.OFF -> AudioRepeatMode.ONE
            AudioRepeatMode.ONE -> AudioRepeatMode.ALL
            AudioRepeatMode.ALL -> AudioRepeatMode.OFF
        }
        _playbackState.update { it.copy(repeatMode = nextMode) }
        mediaController?.repeatMode = when (nextMode) {
            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            AudioRepeatMode.ONE -> Player.REPEAT_MODE_ONE
            AudioRepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _playbackState.update { it.copy(sleepTimerRemainingSeconds = null) }
            return
        }
        val totalSeconds = minutes * 60
        _playbackState.update { it.copy(sleepTimerRemainingSeconds = totalSeconds) }
        sleepTimerJob = scope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _playbackState.update { it.copy(sleepTimerRemainingSeconds = remaining) }
            }
            if (isActive) {
                mediaController?.pause()
                _playbackState.update { it.copy(sleepTimerRemainingSeconds = null) }
            }
        }
    }

    private suspend fun ensureController(): MediaController = controllerMutex.withLock {
        mediaController?.let { return it }

        val sessionToken = SessionToken(
            context,
            ComponentName(context, QuranAudioService::class.java),
        )
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        val controller = suspendCancellableCoroutine { cont ->
            future.addListener(
                {
                    runCatching { future.get() }
                        .onSuccess { if (cont.isActive) cont.resume(it) }
                        .onFailure { if (cont.isActive) cont.resumeWithException(it) }
                },
                ContextCompat.getMainExecutor(context),
            )
        }

        controller.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    syncControllerState(controller)
                    if (isPlaying) startPositionTicker(controller) else stopPositionTicker()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    syncControllerState(controller)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    syncControllerState(controller)
                }

                override fun onPlayerError(error: PlaybackException) {
                    val surahLabel = _playbackState.value.surahNameEnglish.takeIf { it.isNotBlank() }
                        ?: "recitation"
                    _playbackState.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Could not play $surahLabel. Check your internet connection or try another reciter.",
                        )
                    }
                }
            },
        )
        controller.setPlaybackSpeed(_playbackState.value.playbackSpeed)
        controller.repeatMode = when (_playbackState.value.repeatMode) {
            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
            AudioRepeatMode.ONE -> Player.REPEAT_MODE_ONE
            AudioRepeatMode.ALL -> Player.REPEAT_MODE_ALL
        }
        mediaController = controller
        controller
    }

    private fun startPositionTicker(controller: MediaController) {
        if (positionTickerJob?.isActive == true) return
        positionTickerJob = scope.launch {
            while (isActive && controller.isPlaying) {
                syncControllerState(controller)
                delay(500L)
            }
        }
    }

    private fun stopPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = null
    }

    private fun syncControllerState(controller: MediaController) {
        if (activeTracks.isEmpty()) return
        val currentTrack = activeTracks.getOrNull(controller.currentMediaItemIndex)
        _playbackState.update { current ->
            current.copy(
                currentSurahId = currentTrack?.surahId ?: current.currentSurahId,
                surahNameEnglish = currentTrack?.surahNameEnglish ?: current.surahNameEnglish,
                surahNameArabic = currentTrack?.surahNameArabic ?: current.surahNameArabic,
                isPlaying = controller.isPlaying,
                isBuffering = controller.playbackState == Player.STATE_BUFFERING,
                positionMs = controller.currentPosition.coerceAtLeast(0L),
                durationMs = controller.duration.coerceAtLeast(0L),
            )
        }
    }
}
