package com.pichipie.pichinote.ui.screen.recording

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pichipie.pichinote.service.RecordingService
import com.pichipie.pichinote.util.AudioQuality
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * ViewModel for the recording screen.
 *
 * KEY DESIGN: [bindAndStart] atomically queues the audio quality so that
 * [onServiceConnected] immediately calls [startRecording] the moment the
 * service binder arrives. This eliminates the race condition where
 * startRecording was called before the binder was ready.
 */
class RecordingViewModel : ViewModel() {

    // ── State ─────────────────────────────────────────────────────────────────

    private val _uiState = MutableStateFlow<RecordingService.RecordingState>(
        RecordingService.RecordingState.Idle
    )
    val uiState: StateFlow<RecordingService.RecordingState> = _uiState.asStateFlow()

    // ── Service binding ───────────────────────────────────────────────────────

    private var service: RecordingService? = null
    private var bound = false

    /** Quality queued before the service binder arrives. */
    private var pendingQuality: AudioQuality? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val b = binder as? RecordingService.RecordingBinder ?: return
            val svc = b.getService()
            service = svc
            bound = true

            // Mirror service state into our UI StateFlow
            viewModelScope.launch {
                svc.state.collect { _uiState.value = it }
            }

            // If startRecording was requested before the binder arrived, fire it now
            pendingQuality?.let { quality ->
                pendingQuality = null
                svc.startRecording(quality)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            // Service process died unexpectedly — reflect error state
            service = null
            bound = false
            if (_uiState.value is RecordingService.RecordingState.Recording ||
                _uiState.value is RecordingService.RecordingState.Paused) {
                _uiState.value = RecordingService.RecordingState.Error(
                    "Recording service disconnected unexpectedly."
                )
            }
        }
    }

    /**
     * Starts the foreground service and binds to it.
     * Recording begins automatically once the binder arrives.
     * Safe to call multiple times — duplicate calls are ignored.
     */
    fun bindAndStart(context: Context, quality: AudioQuality) {
        if (bound) return  // already connected
        pendingQuality = quality
        _uiState.value = RecordingService.RecordingState.Idle  // reset if re-entering

        val intent = Intent(context, RecordingService::class.java)
        try {
            context.startForegroundService(intent)
            context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } catch (e: Exception) {
            pendingQuality = null
            _uiState.value = RecordingService.RecordingState.Error(
                "Could not start recording service: ${e.message}"
            )
        }
    }

    /**
     * Safely unbinds from the service.
     * Does NOT stop the service — the service stops itself after recording is done.
     */
    fun safeUnbind(context: Context) {
        if (bound) {
            try { context.unbindService(connection) } catch (_: Exception) {}
            bound = false
        }
        service = null
    }

    // ── Recording controls ────────────────────────────────────────────────────

    fun pauseRecording() {
        service?.pauseRecording()
    }

    fun resumeRecording() {
        service?.resumeRecording()
    }

    fun stopRecording() {
        service?.stopRecording()
    }

    /**
     * Cancels and discards the current recording. Unbinds from the service.
     */
    fun cancelAndUnbind(context: Context) {
        try {
            service?.cancelRecording()
        } catch (_: Exception) {}
        safeUnbind(context)
        _uiState.value = RecordingService.RecordingState.Idle
    }

    fun resetToIdle() {
        service?.resetToIdle()
        _uiState.value = RecordingService.RecordingState.Idle
    }

    fun getWaveformData(): List<Float> = service?.getWaveformData() ?: emptyList()

    override fun onCleared() {
        super.onCleared()
        // Intentionally do NOT unbind here. The service must survive ViewModel
        // teardown during configuration changes mid-recording.
    }
}
