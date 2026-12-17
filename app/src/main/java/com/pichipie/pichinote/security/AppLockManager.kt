package com.pichipie.pichinote.security

import android.app.Activity
import android.content.Context
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.pichipie.pichinote.data.preferences.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Singleton that manages App Lock state across the application lifecycle.
 *
 * When App Lock is enabled:
 * - On app launch: [isLocked] is true → AppLockScreen is shown.
 * - After successful authentication: [isLocked] becomes false.
 * - On background (onStop): a timer starts; if [autoLockDelayMs] elapses
 *   before foreground, [isLocked] becomes true again.
 */
object AppLockManager : DefaultLifecycleObserver {

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var backgroundTimestamp = 0L
    private var autoLockDelayMs = AppPreferences.LOCK_IMMEDIATELY

    fun init(context: Context, preferences: AppPreferences) {
        scope.launch {
            autoLockDelayMs = preferences.autoLockDelayMs.first()
            val appLockEnabled = preferences.isAppLockEnabled.first()
            _isLocked.value = appLockEnabled
        }
    }

    /** Call after the user successfully authenticates (PIN or biometric). */
    fun unlock() {
        _isLocked.value = false
    }

    /** Forcefully lock the app (e.g. from settings). */
    fun lock() {
        _isLocked.value = true
    }

    fun updateAutoLockDelay(delayMs: Long) {
        autoLockDelayMs = delayMs
    }

    // ── Lifecycle hooks ───────────────────────────────────────────────────────

    override fun onStop(owner: LifecycleOwner) {
        backgroundTimestamp = System.currentTimeMillis()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (_isLocked.value) return  // already locked, nothing to do
        val elapsed = System.currentTimeMillis() - backgroundTimestamp
        if (backgroundTimestamp > 0 && elapsed >= autoLockDelayMs) {
            _isLocked.value = true
        }
    }

    // ── Activity-level hooks (called from MainActivity) ───────────────────────

    /** Called from Activity.onPause() */
    fun onPause() {
        backgroundTimestamp = System.currentTimeMillis()
    }

    /** Called from Activity.onResume() */
    fun onResume() {
        if (_isLocked.value) return
        if (autoLockDelayMs == AppPreferences.LOCK_IMMEDIATELY && backgroundTimestamp > 0) {
            _isLocked.value = true
            return
        }
        val elapsed = System.currentTimeMillis() - backgroundTimestamp
        if (backgroundTimestamp > 0 && elapsed >= autoLockDelayMs) {
            _isLocked.value = true
        }
    }
}
