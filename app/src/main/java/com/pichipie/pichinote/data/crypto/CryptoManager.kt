package com.pichipie.pichinote.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.InputStream
import java.io.OutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages AES-256-GCM encryption/decryption via the Android Keystore.
 *
 * Security properties:
 * - Keys are stored in the Android Keystore hardware-backed TEE (where available).
 * - AES-256-GCM provides authenticated encryption — tampering is detected.
 * - A fresh 12-byte IV is generated for each encryption operation.
 * - IV is prepended to the ciphertext: [IV(12 bytes) | TAG+CIPHERTEXT(n bytes)]
 * - Keys are NEVER written to disk, SharedPreferences, or any plain-text store.
 * - Keys require user authentication if the device has a screen lock set.
 *
 * KEY LOSS IMPLICATIONS:
 * If the Android Keystore is cleared (factory reset, certain OS updates),
 * all encrypted recordings become permanently unrecoverable. Users should
 * use the manual encrypted backup feature before factory resetting.
 *
 * KEY ALIAS CONVENTION:
 * - Audio files:  [AUDIO_KEY_ALIAS]
 * - Backup files: [BACKUP_KEY_ALIAS]
 */
class CryptoManager {

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val AUDIO_KEY_ALIAS  = "pichipie.pichinote.audio_key"
        const val BACKUP_KEY_ALIAS = "pichipie.pichinote.backup_key"

        private const val ALGORITHM  = KeyProperties.KEY_ALGORITHM_AES
        private const val BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM
        private const val PADDING    = KeyProperties.ENCRYPTION_PADDING_NONE
        private const val TRANSFORMATION = "$ALGORITHM/$BLOCK_MODE/$PADDING"

        private const val KEY_SIZE_BITS = 256
        private const val GCM_IV_SIZE   = 12   // bytes — 96-bit IV as per NIST recommendation
        private const val GCM_TAG_SIZE  = 128  // bits — full 128-bit authentication tag
    }

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    }

    // ── Key Management ────────────────────────────────────────────────────────

    /**
     * Returns the key for [alias], creating it if it doesn't exist.
     * Key generation happens in the Keystore — the key material never
     * leaves the secure hardware.
     */
    fun getOrCreateKey(alias: String): SecretKey {
        return if (keyStore.containsAlias(alias)) {
            (keyStore.getEntry(alias, null) as KeyStore.SecretKeyEntry).secretKey
        } else {
            generateKey(alias)
        }
    }

    private fun generateKey(alias: String): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(ALGORITHM, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setKeySize(KEY_SIZE_BITS)
            .setBlockModes(BLOCK_MODE)
            .setEncryptionPaddings(PADDING)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    /** Deletes the key for [alias] from the Keystore. NON-REVERSIBLE. */
    fun deleteKey(alias: String) {
        if (keyStore.containsAlias(alias)) {
            keyStore.deleteEntry(alias)
        }
    }

    fun hasKey(alias: String): Boolean = keyStore.containsAlias(alias)

    // ── Encryption ────────────────────────────────────────────────────────────

    /**
     * Encrypts [plaintext] and writes [IV | CIPHERTEXT] to [outputStream].
     *
     * The IV is generated randomly by the Keystore cipher and prepended
     * so the decrypt method can read it back.
     */
    fun encrypt(plaintext: ByteArray, alias: String, outputStream: OutputStream) {
        val key = getOrCreateKey(alias)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv  // Keystore-generated random IV
        outputStream.write(iv)                          // write 12-byte IV
        val ciphertext = cipher.doFinal(plaintext)
        outputStream.write(ciphertext)
    }

    /**
     * Reads the IV from [inputStream], then decrypts the remaining bytes.
     * Returns the plaintext, or null if authentication fails (tampered data).
     */
    fun decrypt(alias: String, inputStream: InputStream): ByteArray? {
        return try {
            val key = getOrCreateKey(alias)
            val iv = ByteArray(GCM_IV_SIZE)
            val ivBytesRead = inputStream.read(iv)
            if (ivBytesRead != GCM_IV_SIZE) return null

            val ciphertext = inputStream.readBytes()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_SIZE, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)
            cipher.doFinal(ciphertext)
        } catch (e: Exception) {
            null  // authentication tag mismatch — data tampered or wrong key
        }
    }

    // ── Streaming Encryption ──────────────────────────────────────────────────

    /**
     * Creates an [OutputStream] that encrypts written bytes to [wrapped].
     * Writes the IV header on the first [write] call.
     *
     * Use for large audio files to avoid loading entire file into RAM.
     */
    fun encryptingOutputStream(alias: String, wrapped: OutputStream): EncryptingOutputStream {
        val key = getOrCreateKey(alias)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return EncryptingOutputStream(cipher, wrapped)
    }

    /**
     * Creates an [InputStream] that decrypts bytes from [wrapped].
     * Reads the IV header before returning.
     */
    fun decryptingInputStream(alias: String, wrapped: InputStream): DecryptingInputStream? {
        return try {
            val key = getOrCreateKey(alias)
            val iv = ByteArray(GCM_IV_SIZE)
            val read = wrapped.read(iv)
            if (read != GCM_IV_SIZE) return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_SIZE, iv))
            DecryptingInputStream(cipher, wrapped)
        } catch (e: Exception) {
            null
        }
    }
}
