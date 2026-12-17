package com.pichipie.pichinote.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.MessageDigest

/**
 * Manages the App Lock PIN.
 *
 * The PIN is hashed with SHA-256 before storage. The hash is stored in
 * EncryptedSharedPreferences backed by the Android Keystore — it is
 * never stored as plain text.
 *
 * SECURITY NOTES:
 * - SHA-256 is used here as a fast verifier for a short PIN. In production,
 *   consider PBKDF2 for offline brute-force resistance. For a local-only
 *   app without network attack surface, SHA-256 provides acceptable protection.
 * - The PIN is never stored in plain text.
 * - No PIN recovery mechanism exists — if lost, the user must disable App Lock
 *   (which requires knowing the current PIN).
 */
class PinManager(private val context: Context) {

    companion object {
        private const val PREFS_FILE = "pichi_secure_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_LENGTH = "pin_length"
        private const val MASTER_KEY_ALIAS = "pichipie.pichinote.master_key"
    }

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context, MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /** Returns true if a PIN has been set. */
    fun isPinSet(): Boolean = prefs.contains(KEY_PIN_HASH)

    /**
     * Sets a new PIN. Replaces any existing PIN.
     * @param pin the raw PIN string (4–8 digits recommended).
     */
    fun setPin(pin: String) {
        prefs.edit()
            .putString(KEY_PIN_HASH, hash(pin))
            .putInt(KEY_PIN_LENGTH, pin.length)
            .apply()
    }

    /**
     * Returns the length of the stored PIN (for showing the correct number
     * of dots on the lock screen without revealing the PIN itself).
     * Returns 4 as a safe default if not set.
     */
    fun getPinLength(): Int = prefs.getInt(KEY_PIN_LENGTH, 4)

    /**
     * Verifies [pin] against the stored hash.
     * @return true if the PIN matches.
     */
    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return stored == hash(pin)
    }

    /** Removes the stored PIN. */
    fun clearPin() {
        prefs.edit().remove(KEY_PIN_HASH).remove(KEY_PIN_LENGTH).apply()
    }

    private fun hash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
