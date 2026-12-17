package com.pichipie.pichinote.data.crypto

import android.content.Context
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream

/**
 * Streaming cipher [OutputStream] that encrypts data written to it.
 * The IV is written to [wrapped] immediately on construction.
 */
class EncryptingOutputStream(
    private val cipher: Cipher,
    wrapped: OutputStream
) : java.io.OutputStream() {

    private val cipherOut: CipherOutputStream

    init {
        // Write IV header before any ciphertext
        wrapped.write(cipher.iv)
        cipherOut = CipherOutputStream(wrapped, cipher)
    }

    override fun write(b: Int) = cipherOut.write(b)
    override fun write(b: ByteArray) = cipherOut.write(b)
    override fun write(b: ByteArray, off: Int, len: Int) = cipherOut.write(b, off, len)
    override fun flush() = cipherOut.flush()
    override fun close() = cipherOut.close()
}

/**
 * Streaming cipher [InputStream] that decrypts data read from it.
 * The IV must have already been consumed from [wrapped] before construction.
 */
class DecryptingInputStream(
    cipher: Cipher,
    wrapped: java.io.InputStream
) : java.io.InputStream() {

    private val cipherIn = CipherInputStream(wrapped, cipher)

    override fun read(): Int = cipherIn.read()
    override fun read(b: ByteArray): Int = cipherIn.read(b)
    override fun read(b: ByteArray, off: Int, len: Int): Int = cipherIn.read(b, off, len)
    override fun close() = cipherIn.close()
}

// Re-export java.io types used above
private typealias OutputStream = java.io.OutputStream

/**
 * High-level helper for encrypting/decrypting audio files on disk.
 *
 * All audio files live in [recordingsDir] with the ".enc" extension.
 * Temp cleartext files for playback go in [tempDir] and must be deleted
 * immediately after the player releases them.
 */
class EncryptedFileHelper(
    private val context: Context,
    private val cryptoManager: CryptoManager
) {
    val recordingsDir: File by lazy {
        File(context.filesDir, "recordings").also { it.mkdirs() }
    }

    val tempDir: File by lazy {
        File(context.cacheDir, "temp").also { it.mkdirs() }
    }

    val exportsDir: File by lazy {
        File(context.filesDir, "exports").also { it.mkdirs() }
    }

    /** Returns the encrypted destination file path for a new recording. */
    fun encryptedFileFor(recordingId: String, extension: String): File =
        File(recordingsDir, "$recordingId.$extension.enc")

    /**
     * Encrypts the raw audio file at [sourceFile] to an ".enc" file.
     * The source file is deleted after successful encryption.
     *
     * @return the encrypted [File], or null on failure.
     */
    fun encryptAudioFile(sourceFile: File, recordingId: String, extension: String): File? {
        val destFile = encryptedFileFor(recordingId, extension)
        return try {
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destFile).use { output ->
                    val encStream = cryptoManager.encryptingOutputStream(
                        CryptoManager.AUDIO_KEY_ALIAS, output
                    )
                    input.copyTo(encStream)
                    encStream.close()
                }
            }
            sourceFile.delete()
            destFile
        } catch (e: Exception) {
            destFile.delete()
            null
        }
    }

    /**
     * Decrypts an encrypted audio file to a temp cleartext file for playback.
     *
     * IMPORTANT: The caller MUST delete [tempFile] after playback is complete.
     *
     * @return a temporary cleartext [File] for ExoPlayer, or null on failure.
     */
    fun decryptToTemp(encryptedFile: File, extension: String): File? {
        val tempFile = File(tempDir, "play_${System.currentTimeMillis()}.$extension")
        return try {
            FileInputStream(encryptedFile).use { input ->
                val decStream = cryptoManager.decryptingInputStream(
                    CryptoManager.AUDIO_KEY_ALIAS, input
                ) ?: return null
                FileOutputStream(tempFile).use { output ->
                    decStream.copyTo(output)
                }
            }
            tempFile
        } catch (e: Exception) {
            tempFile.delete()
            null
        }
    }

    /** Deletes all temp files. Called on app startup and after playback. */
    fun clearTempFiles() {
        tempDir.listFiles()?.forEach { it.delete() }
    }

    /** Returns total bytes used by all encrypted recordings. */
    fun totalRecordingsSize(): Long =
        recordingsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
}
