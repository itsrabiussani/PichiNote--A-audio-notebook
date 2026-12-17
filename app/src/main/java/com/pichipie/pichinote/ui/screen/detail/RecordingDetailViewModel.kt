package com.pichipie.pichinote.ui.screen.detail

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.model.RecordingWithDetails
import com.pichipie.pichinote.data.repository.RecordingRepository
import com.pichipie.pichinote.domain.usecase.export.ExportRecordingUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File

class RecordingDetailViewModel(
    private val repository: RecordingRepository,
    private val fileHelper: EncryptedFileHelper
) : ViewModel() {

    private val _recording = MutableStateFlow<RecordingWithDetails?>(null)
    val recording: StateFlow<RecordingWithDetails?> = _recording.asStateFlow()

    // ── Playback state ───────────────────────────────────────────────────────
    private var player: ExoPlayer? = null
    private var tempPlaybackFile: File? = null
    private var positionPollingJob: Job? = null
    private var sleepTimerJob: Job? = null

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    /** Remaining sleep timer ms, null = no timer active */
    private val _sleepTimerRemainingMs = MutableStateFlow<Long?>(null)
    val sleepTimerRemainingMs: StateFlow<Long?> = _sleepTimerRemainingMs.asStateFlow()

    private val _deleteComplete = MutableStateFlow(false)
    val deleteComplete: StateFlow<Boolean> = _deleteComplete.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // ── Export ──────────────────────────────────────────────────────────────
    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    fun exportM4a(context: Context, outputUri: Uri) = export(context, outputUri, ExportRecordingUseCase.ExportFormat.M4A)
    fun exportMp3(context: Context, outputUri: Uri) = export(context, outputUri, ExportRecordingUseCase.ExportFormat.MP3)

    private fun export(context: Context, outputUri: Uri, format: ExportRecordingUseCase.ExportFormat) {
        val rec = _recording.value?.recording ?: return
        _isExporting.value = true
        viewModelScope.launch {
            val result = ExportRecordingUseCase(context, fileHelper).execute(rec, outputUri, format)
            _exportStatus.value = when (result) {
                is ExportRecordingUseCase.Result.Success -> "Export complete!"
                is ExportRecordingUseCase.Result.Failure -> "Export failed: ${result.reason}"
            }
            _isExporting.value = false
        }
    }

    fun dismissExportStatus() { _exportStatus.value = null }

    fun loadRecording(id: String) {
        viewModelScope.launch {
            repository.observeById(id).collect { _recording.value = it }
        }
    }

    // ── Playback ─────────────────────────────────────────────────────────────

    fun initPlayer(context: Context) {
        if (player != null) return
        player = ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    _isPlaying.value = playing
                    if (playing) startPositionPolling() else stopPositionPolling()
                }
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_ENDED) {
                        _isPlaying.value = false
                        _playbackPositionMs.value = 0L
                        seekTo(0)
                        stopPositionPolling()
                    }
                }
            })
        }
    }

    fun play() {
        val rec = _recording.value?.recording ?: return
        val p = player ?: return

        if (p.isPlaying) { p.pause(); return }
        if (p.currentMediaItem != null) { p.play(); return }

        viewModelScope.launch {
            val encFile = File(rec.filePath)
            if (!encFile.exists()) { _error.value = "Recording file not found."; return@launch }
            val temp = fileHelper.decryptToTemp(encFile, rec.audioFormat)
            if (temp == null) { _error.value = "Failed to decrypt recording."; return@launch }
            tempPlaybackFile = temp
            p.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(temp)))
            p.prepare()
            p.setPlaybackSpeed(_playbackSpeed.value)
            p.repeatMode = if (_isLooping.value) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            p.play()
        }
    }

    fun pause() { player?.pause() }

    fun seekTo(positionMs: Long) {
        player?.seekTo(positionMs)
        _playbackPositionMs.value = positionMs
    }

    /** Seek to a fraction [0.0, 1.0] of the total duration */
    fun seekToFraction(fraction: Float) {
        val duration = player?.duration?.takeIf { it > 0 } ?: return
        seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
    }

    fun seekForward(ms: Long = 15_000L) {
        player?.let { seekTo((it.currentPosition + ms).coerceAtMost(it.duration)) }
    }

    fun seekBack(ms: Long = 15_000L) {
        player?.let { seekTo((it.currentPosition - ms).coerceAtLeast(0L)) }
    }

    fun setSpeed(speed: Float) {
        _playbackSpeed.value = speed
        player?.setPlaybackSpeed(speed)
    }

    fun toggleLoop() {
        val newVal = !_isLooping.value
        _isLooping.value = newVal
        player?.repeatMode = if (newVal) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
    }

    /** Set sleep timer. Pass null to cancel. durationMs: 15m=900_000, 30m=1_800_000, 1h=3_600_000 */
    fun setSleepTimer(durationMs: Long?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (durationMs == null) { _sleepTimerRemainingMs.value = null; return }
        _sleepTimerRemainingMs.value = durationMs
        sleepTimerJob = viewModelScope.launch {
            var remaining = durationMs
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1_000
                _sleepTimerRemainingMs.value = remaining
            }
            player?.pause()
            _sleepTimerRemainingMs.value = null
        }
    }

    fun getPosition(): Long = player?.currentPosition ?: 0L
    fun getDuration(): Long = player?.duration?.takeIf { it > 0 } ?: 0L

    // ── Metadata edits ───────────────────────────────────────────────────────

    fun rename(newTitle: String) {
        val rec = _recording.value?.recording ?: return
        viewModelScope.launch { repository.update(rec.copy(title = newTitle)) }
    }

    fun updateNotes(notes: String) {
        val rec = _recording.value?.recording ?: return
        viewModelScope.launch { repository.update(rec.copy(notes = notes.ifBlank { null })) }
    }

    fun toggleFavorite() {
        val d = _recording.value ?: return
        viewModelScope.launch { repository.setFavorite(d.recording.id, !d.recording.isFavorite) }
    }

    fun toggleArchive() {
        val d = _recording.value ?: return
        viewModelScope.launch { repository.setArchived(d.recording.id, !d.recording.isArchived) }
    }

    fun delete() {
        val rec = _recording.value?.recording ?: return
        viewModelScope.launch {
            releasePlayer()
            repository.delete(rec)
            _deleteComplete.value = true
        }
    }

    // ── Position polling ─────────────────────────────────────────────────────

    private fun startPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = viewModelScope.launch {
            while (true) {
                _playbackPositionMs.value = player?.currentPosition ?: 0L
                delay(100)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    // ── Cleanup ──────────────────────────────────────────────────────────────

    private fun releasePlayer() {
        stopPositionPolling()
        sleepTimerJob?.cancel()
        player?.release()
        player = null
        tempPlaybackFile?.delete()
        tempPlaybackFile = null
    }

    override fun onCleared() {
        releasePlayer()
        super.onCleared()
    }
}
