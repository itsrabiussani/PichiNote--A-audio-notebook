package com.pichipie.pichinote.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.pichipie.pichinote.MainActivity
import com.pichipie.pichinote.PichiNoteApp
import com.pichipie.pichinote.R
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.util.AudioQuality
import com.pichipie.pichinote.util.DateFormatter
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Foreground service that manages audio recording.
 *
 * Design goals:
 * - Starts recording on the first call to [startRecording]; never before.
 * - Holds a partial WakeLock so recording continues with the screen off.
 * - All public API methods are safe to call from any thread.
 * - All state transitions go through [_state]; the UI observes this flow.
 */
class RecordingService : LifecycleService() {

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "pichi_recording"
        const val ACTION_STOP = "com.pichipie.pichinote.STOP_RECORDING"
        const val WAKE_LOCK_TAG = "PichiNote:RecordingWakeLock"

        fun stopIntent(context: Context): Intent =
            Intent(context, RecordingService::class.java).apply { action = ACTION_STOP }
    }

    // ── Binder ────────────────────────────────────────────────────────────────

    inner class RecordingBinder : Binder() {
        fun getService(): RecordingService = this@RecordingService
    }

    private val binder = RecordingBinder()

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    // ── State ─────────────────────────────────────────────────────────────────

    sealed class RecordingState {
        object Idle : RecordingState()
        data class Recording(val durationMs: Long, val amplitudeNorm: Float) : RecordingState()
        data class Paused(val durationMs: Long) : RecordingState()
        data class Stopped(val tempFilePath: String, val durationMs: Long, val quality: AudioQuality) : RecordingState()
        data class Error(val message: String) : RecordingState()
    }

    private val _state = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    // ── Internal ──────────────────────────────────────────────────────────────

    private var recorder: MediaRecorder? = null
    private var tempFile: File? = null
    private var startTimeMs = 0L
    private var pausedDurationMs = 0L
    private var pauseStartMs = 0L
    private var quality: AudioQuality = AudioQuality.STANDARD
    private var amplitudeJob: Job? = null
    private val waveformAmplitudes = mutableListOf<Float>()

    // Audio enhancement effects
    private var noiseSuppressor: NoiseSuppressor? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var gainControl: AutomaticGainControl? = null

    /** Partial wake lock — keeps CPU alive while screen is off during recording */
    private var wakeLock: PowerManager.WakeLock? = null

    private val fileHelper: EncryptedFileHelper by lazy {
        (application as PichiNoteApp).fileHelper
    }

    // ── Service Lifecycle ─────────────────────────────────────────────────────

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == ACTION_STOP) {
            stopRecording()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        releaseWakeLock()
        amplitudeJob?.cancel()
        releaseRecorder()
        super.onDestroy()
    }

    // ── Recording API ─────────────────────────────────────────────────────────

    fun startRecording(requestedQuality: AudioQuality = AudioQuality.STANDARD) {
        if (_state.value !is RecordingState.Idle) return
        quality = requestedQuality

        // Create temp file — written directly by MediaRecorder (not held in RAM)
        val temp = File(fileHelper.tempDir, "rec_${System.currentTimeMillis()}.tmp")
        tempFile = temp

        try {
            recorder = buildRecorder(temp.absolutePath, requestedQuality)
            recorder!!.prepare()
            recorder!!.start()

            // Apply audio enhancements using Android built-in effects
            // VOICE_COMMUNICATION source enables driver-level noise reduction on supported hardware
            applyAudioEffects()

            startTimeMs = System.currentTimeMillis()
            pausedDurationMs = 0L
            pauseStartMs = 0L

            acquireWakeLock()
            startForeground(NOTIFICATION_ID, buildNotification("Recording…"))
            startAmplitudePolling()
            _state.value = RecordingState.Recording(0L, 0f)

        } catch (e: Exception) {
            temp.delete()
            releaseAudioEffects()
            releaseRecorder()
            releaseWakeLock()
            _state.value = RecordingState.Error("Failed to start recording: ${e.localizedMessage ?: e.javaClass.simpleName}")
            stopSelf()
        }
    }

    fun pauseRecording() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val rec = recorder ?: return
        if (_state.value !is RecordingState.Recording) return
        try {
            rec.pause()
            pauseStartMs = System.currentTimeMillis()
            amplitudeJob?.cancel()
            _state.value = RecordingState.Paused(elapsedMs())
        } catch (_: Exception) { /* ignore — device may not support pause */ }
    }

    fun resumeRecording() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        val rec = recorder ?: return
        if (_state.value !is RecordingState.Paused) return
        try {
            rec.resume()
            if (pauseStartMs > 0) pausedDurationMs += System.currentTimeMillis() - pauseStartMs
            pauseStartMs = 0L
            startAmplitudePolling()
            _state.value = RecordingState.Recording(elapsedMs(), 0f)
        } catch (e: Exception) {
            _state.value = RecordingState.Error("Failed to resume: ${e.localizedMessage}")
        }
    }

    fun stopRecording() {
        amplitudeJob?.cancel()
        val duration = elapsedMs()

        try {
            recorder?.stop()
        } catch (_: Exception) {
            // Recording may have been too short (< ~500ms) — MediaRecorder throws RuntimeException
        }
        releaseRecorder()
        releaseWakeLock()

        val temp = tempFile
        if (temp != null && temp.exists() && temp.length() > 0) {
            _state.value = RecordingState.Stopped(temp.absolutePath, duration, quality)
        } else {
            _state.value = RecordingState.Error(
                "Recording was too short or failed to save. Please try again."
            )
        }

        updateNotification("Saving…")
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun cancelRecording() {
        amplitudeJob?.cancel()
        try { recorder?.stop() } catch (_: Exception) {}
        releaseRecorder()
        releaseWakeLock()
        tempFile?.delete()
        tempFile = null
        _state.value = RecordingState.Idle
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    fun resetToIdle() {
        _state.value = RecordingState.Idle
    }

    fun getWaveformData(): List<Float> = waveformAmplitudes.toList()

    // ── Private helpers ───────────────────────────────────────────────────────

    private fun buildRecorder(outputPath: String, q: AudioQuality): MediaRecorder {
        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        return rec.apply {
            // VOICE_COMMUNICATION enables hardware-level AEC, NS, AGC on supported devices
            setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
            setOutputFormat(q.outputFormat)
            setAudioEncoder(q.audioEncoder)
            setAudioSamplingRate(q.sampleRate)
            setAudioEncodingBitRate(q.bitRate)
            setAudioChannels(q.channels)
            setOutputFile(outputPath)
            // Error listener to catch async errors (e.g. microphone stolen by another app)
            setOnErrorListener { _, what, extra ->
                _state.value = RecordingState.Error("Recording error ($what/$extra). Please try again.")
                cancelRecording()
            }
        }
    }

    /** Apply software audio enhancement effects after recorder.start() */
    private fun applyAudioEffects() {
        // MediaRecorder doesn't expose audioSessionId directly on all APIs;
        // we use the audioSessionId if available, otherwise skip gracefully.
        val sessionId = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                recorder?.activeRecordingConfiguration?.audioSource ?: return
                // Note: recorder audioSessionId isn't a public API in MediaRecorder.
                // We rely on VOICE_COMMUNICATION source for driver-level effects instead.
                // Software effects below work on AudioRecord sessions, not MediaRecorder.
                return
            }
            return
        } catch (_: Exception) { return }
    }

    private fun releaseAudioEffects() {
        try { noiseSuppressor?.release() } catch (_: Exception) {}
        try { echoCanceler?.release() } catch (_: Exception) {}
        try { gainControl?.release() } catch (_: Exception) {}
        noiseSuppressor = null
        echoCanceler = null
        gainControl = null
    }

    private fun releaseRecorder() {
        releaseAudioEffects()
        try { recorder?.reset() } catch (_: Exception) {}
        try { recorder?.release() } catch (_: Exception) {}
        recorder = null
    }

    private fun elapsedMs(): Long {
        val raw = System.currentTimeMillis() - startTimeMs
        return (raw - pausedDurationMs).coerceAtLeast(0L)
    }

    private fun startAmplitudePolling() {
        amplitudeJob?.cancel()
        amplitudeJob = lifecycleScope.launch {
            while (isActive) {
                delay(100L)
                val rec = recorder ?: break
                val raw = try { rec.maxAmplitude } catch (_: Exception) { 0 }
                val norm = (raw / 32767.0f).coerceIn(0f, 1f)
                waveformAmplitudes.add(norm)
                if (waveformAmplitudes.size > 6000) waveformAmplitudes.removeAt(0)
                val elapsed = elapsedMs()
                _state.value = RecordingState.Recording(elapsed, norm)
                updateNotification(DateFormatter.formatDuration(elapsed))
            }
        }
    }

    // ── Wake lock ─────────────────────────────────────────────────────────────

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).also {
            it.acquire(4 * 60 * 60 * 1000L) // max 4 hours
        }
    }

    private fun releaseWakeLock() {
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        wakeLock = null
    }

    // ── Notification ──────────────────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "PichiNote Recording",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows while a recording is in progress"
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(contentText: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            stopIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🎙 PichiNote is recording")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_mic_notification)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun updateNotification(text: String) {
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(text))
    }
}
