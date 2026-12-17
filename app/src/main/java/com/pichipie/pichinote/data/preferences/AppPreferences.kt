package com.pichipie.pichinote.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pichi_prefs")

/**
 * All non-sensitive application preferences stored via DataStore.
 *
 * IMPORTANT: Do NOT store the PIN hash here — use [PinManager] which uses
 * EncryptedSharedPreferences backed by the Android Keystore.
 */
class AppPreferences(private val context: Context) {

    companion object {
        // Onboarding
        val KEY_ONBOARDING_DONE    = booleanPreferencesKey("onboarding_done")

        // User Profile
        val KEY_USER_NAME          = stringPreferencesKey("user_name")
        val KEY_USER_AVATAR_PATH   = stringPreferencesKey("user_avatar_path")

        // Security / App Lock
        val KEY_APP_LOCK_ENABLED   = booleanPreferencesKey("app_lock_enabled")
        val KEY_BIOMETRIC_ENABLED  = booleanPreferencesKey("biometric_enabled")
        val KEY_AUTO_LOCK_DELAY_MS = longPreferencesKey("auto_lock_delay_ms")
        val KEY_PIN_SET            = booleanPreferencesKey("pin_set")

        // Audio
        val KEY_AUDIO_QUALITY      = stringPreferencesKey("audio_quality")
        val KEY_AUTO_NAMING        = booleanPreferencesKey("auto_naming")
        val KEY_SHOW_WAVEFORM      = booleanPreferencesKey("show_waveform")

        // Audio Enhancements (all ON by default)
        val KEY_NOISE_SUPPRESSION  = booleanPreferencesKey("noise_suppression")
        val KEY_AGC                = booleanPreferencesKey("auto_gain_control")
        val KEY_ECHO_CANCEL        = booleanPreferencesKey("echo_cancellation")
        val KEY_RECORDING_COUNTDOWN= booleanPreferencesKey("recording_countdown")

        // Playback
        val KEY_PLAYBACK_SPEED     = floatPreferencesKey("playback_speed")
        val KEY_SKIP_INTERVAL_SEC  = intPreferencesKey("skip_interval_sec")
        val KEY_REMEMBER_POSITION  = booleanPreferencesKey("remember_position")

        // Theme
        val KEY_DARK_THEME         = stringPreferencesKey("dark_theme") // "system", "dark", "light"

        // Auto-lock delay presets (ms)
        const val LOCK_IMMEDIATELY = 0L
        const val LOCK_1_MIN       = 60_000L
        const val LOCK_5_MIN       = 300_000L
    }

    // ── User Profile ─────────────────────────────────────────────────────────

    val userName: Flow<String> = context.dataStore.data
        .map { it[KEY_USER_NAME] ?: "" }

    val userAvatarPath: Flow<String?> = context.dataStore.data
        .map { it[KEY_USER_AVATAR_PATH] }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[KEY_USER_NAME] = name }
    }

    suspend fun setUserAvatarPath(path: String?) {
        context.dataStore.edit {
            if (path != null) it[KEY_USER_AVATAR_PATH] = path
            else it.remove(KEY_USER_AVATAR_PATH)
        }
    }

    // ── Onboarding ───────────────────────────────────────────────────────────

    val isOnboardingDone: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_ONBOARDING_DONE] ?: false }

    /** Alias used by NavGraph */
    val hasSeenOnboarding: Flow<Boolean> = isOnboardingDone

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    /** Alias used by NavGraph */
    suspend fun setHasSeenOnboarding(done: Boolean) = setOnboardingDone(done)

    // ── App Lock ─────────────────────────────────────────────────────────────

    /** App Lock is ON by default as per product spec. */
    val isAppLockEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_APP_LOCK_ENABLED] ?: true }

    val isBiometricEnabled: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_BIOMETRIC_ENABLED] ?: true }

    val autoLockDelayMs: Flow<Long> = context.dataStore.data
        .map { it[KEY_AUTO_LOCK_DELAY_MS] ?: LOCK_IMMEDIATELY }

    val isPinSet: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_PIN_SET] ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockDelay(delayMs: Long) {
        context.dataStore.edit { it[KEY_AUTO_LOCK_DELAY_MS] = delayMs }
    }

    suspend fun setPinSet(set: Boolean) {
        context.dataStore.edit { it[KEY_PIN_SET] = set }
    }

    // ── Audio ─────────────────────────────────────────────────────────────────

    val audioQuality: Flow<String> = context.dataStore.data
        .map { it[KEY_AUDIO_QUALITY] ?: "STANDARD" }

    val autoNaming: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_AUTO_NAMING] ?: true }

    val showWaveform: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_SHOW_WAVEFORM] ?: true }

    suspend fun setAudioQuality(quality: String) {
        context.dataStore.edit { it[KEY_AUDIO_QUALITY] = quality }
    }

    suspend fun setAutoNaming(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AUTO_NAMING] = enabled }
    }

    suspend fun setShowWaveform(enabled: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_WAVEFORM] = enabled }
    }

    // ── Audio Enhancements ────────────────────────────────────────────────────

    val noiseSuppression: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_NOISE_SUPPRESSION] ?: true }

    val autoGainControl: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_AGC] ?: true }

    val echoCancellation: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_ECHO_CANCEL] ?: true }

    val recordingCountdown: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_RECORDING_COUNTDOWN] ?: false }

    suspend fun setNoiseSuppression(enabled: Boolean) {
        context.dataStore.edit { it[KEY_NOISE_SUPPRESSION] = enabled }
    }

    suspend fun setAutoGainControl(enabled: Boolean) {
        context.dataStore.edit { it[KEY_AGC] = enabled }
    }

    suspend fun setEchoCancellation(enabled: Boolean) {
        context.dataStore.edit { it[KEY_ECHO_CANCEL] = enabled }
    }

    suspend fun setRecordingCountdown(enabled: Boolean) {
        context.dataStore.edit { it[KEY_RECORDING_COUNTDOWN] = enabled }
    }

    // ── Playback ─────────────────────────────────────────────────────────────

    val playbackSpeed: Flow<Float> = context.dataStore.data
        .map { it[KEY_PLAYBACK_SPEED] ?: 1.0f }

    val skipIntervalSec: Flow<Int> = context.dataStore.data
        .map { it[KEY_SKIP_INTERVAL_SEC] ?: 10 }

    val rememberPosition: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_REMEMBER_POSITION] ?: true }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.dataStore.edit { it[KEY_PLAYBACK_SPEED] = speed }
    }

    suspend fun setSkipInterval(seconds: Int) {
        context.dataStore.edit { it[KEY_SKIP_INTERVAL_SEC] = seconds }
    }

    suspend fun setRememberPosition(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMEMBER_POSITION] = enabled }
    }

    // ── Theme ─────────────────────────────────────────────────────────────────

    val darkTheme: Flow<String> = context.dataStore.data
        .map { it[KEY_DARK_THEME] ?: "system" }

    suspend fun setDarkTheme(mode: String) {
        context.dataStore.edit { it[KEY_DARK_THEME] = mode }
    }
}
