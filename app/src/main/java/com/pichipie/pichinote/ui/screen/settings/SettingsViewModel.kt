package com.pichipie.pichinote.ui.screen.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.model.Recording
import com.pichipie.pichinote.data.preferences.AppPreferences
import com.pichipie.pichinote.data.repository.RecordingRepository
import com.pichipie.pichinote.domain.usecase.backup.CreateBackupUseCase
import com.pichipie.pichinote.domain.usecase.backup.RestoreBackupUseCase
import com.pichipie.pichinote.security.AppLockManager
import com.pichipie.pichinote.security.PinManager
import com.pichipie.pichinote.util.AudioQuality
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferences: AppPreferences,
    private val pinManager: PinManager,
    private val recordingRepository: RecordingRepository,
    private val fileHelper: EncryptedFileHelper,
    private val context: Context
) : ViewModel() {

    // ── Prefs flows ─────────────────────────────────────────────────────────────
    val audioQuality: StateFlow<String> = preferences.audioQuality
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "STANDARD")
    val playbackSpeed: StateFlow<Float> = preferences.playbackSpeed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 1.0f)
    val appLockEnabled: StateFlow<Boolean> = preferences.isAppLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val biometricEnabled: StateFlow<Boolean> = preferences.isBiometricEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val autoLockDelay: StateFlow<Long> = preferences.autoLockDelayMs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppPreferences.LOCK_IMMEDIATELY)
    val isPinSet: StateFlow<Boolean> = preferences.isPinSet
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    val showWaveform: StateFlow<Boolean> = preferences.showWaveform
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // Audio enhancements
    val noiseSuppression: StateFlow<Boolean> = preferences.noiseSuppression
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val agcEnabled: StateFlow<Boolean> = preferences.autoGainControl
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val echoCancelEnabled: StateFlow<Boolean> = preferences.echoCancellation
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    // User profile
    val userName: StateFlow<String> = preferences.userName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "")
    val userAvatarPath: StateFlow<String?> = preferences.userAvatarPath
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ── Storage ──────────────────────────────────────────────────────────────
    val totalDbSize: Long get() = context.getDatabasePath("pichinote.db")?.length() ?: 0L
    val totalAudioSize: Long get() = fileHelper.totalRecordingsSize()

    // ── Backup status ─────────────────────────────────────────────────────────
    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking.asStateFlow()

    // ── Settings setters ─────────────────────────────────────────────────────

    fun setAudioQuality(quality: String) = viewModelScope.launch {
        preferences.setAudioQuality(quality)
    }

    fun setPlaybackSpeed(speed: Float) = viewModelScope.launch {
        preferences.setPlaybackSpeed(speed)
    }

    fun setAppLockEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setAppLockEnabled(enabled)
        if (enabled) AppLockManager.lock() else AppLockManager.unlock()
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setBiometricEnabled(enabled)
    }

    fun setAutoLockDelay(delayMs: Long) = viewModelScope.launch {
        preferences.setAutoLockDelay(delayMs)
        AppLockManager.updateAutoLockDelay(delayMs)
    }

    fun setPin(pin: String) = viewModelScope.launch {
        pinManager.setPin(pin)
        preferences.setPinSet(true)
    }

    fun clearPin() = viewModelScope.launch {
        pinManager.clearPin()
        preferences.setPinSet(false)
    }

    fun setShowWaveform(show: Boolean) = viewModelScope.launch {
        preferences.setShowWaveform(show)
    }

    fun setNoiseSuppression(enabled: Boolean) = viewModelScope.launch {
        preferences.setNoiseSuppression(enabled)
    }

    fun setAgcEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setAutoGainControl(enabled)
    }

    fun setEchoCancelEnabled(enabled: Boolean) = viewModelScope.launch {
        preferences.setEchoCancellation(enabled)
    }

    // ── Backup/Restore ───────────────────────────────────────────────────────

    fun createBackup(outputUri: Uri) = viewModelScope.launch {
        _isWorking.value = true
        val result = CreateBackupUseCase(context, fileHelper).execute(outputUri)
        _backupStatus.value = when (result) {
            is CreateBackupUseCase.Result.Success -> "Backup created successfully."
            is CreateBackupUseCase.Result.Failure -> "Backup failed: ${result.reason}"
        }
        _isWorking.value = false
    }

    fun restoreBackup(inputUri: Uri) = viewModelScope.launch {
        _isWorking.value = true
        val result = RestoreBackupUseCase(context, fileHelper).execute(inputUri)
        _backupStatus.value = when (result) {
            is RestoreBackupUseCase.Result.Success -> "Backup restored. Please restart PichiNote."
            is RestoreBackupUseCase.Result.Failure -> "Restore failed: ${result.reason}"
        }
        _isWorking.value = false
    }

    fun dismissBackupStatus() { _backupStatus.value = null }

    // ── Storage ───────────────────────────────────────────────────────────────

    suspend fun getLargestRecordings(): List<Recording> =
        recordingRepository.getAllSortedBySize()
}
