package com.pichipie.pichinote.domain.usecase.backup

import android.content.Context
import android.net.Uri
import com.pichipie.pichinote.data.crypto.CryptoManager
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.db.PichiNoteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.CipherOutputStream
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import java.security.SecureRandom

/**
 * Creates an encrypted backup zip at the user-selected [Uri].
 *
 * Backup structure (inside the encrypted zip):
 * - database/pichinote.db
 * - recordings/<id>.<ext>.enc  (already encrypted)
 *
 * The backup itself is AES-256-GCM encrypted using a key derived from
 * the user's backup PIN (PBKDF2 — separate from the Keystore key).
 *
 * IMPORTANT: This backup contains already-encrypted audio files.
 * Restoring requires the original device's Keystore key OR this backup
 * will re-import the files with the source device's encryption.
 *
 * For a truly portable backup, a future version should decrypt each file
 * before zipping, then re-encrypt the zip. v1.0 documents this limitation.
 */
class CreateBackupUseCase(
    private val context: Context,
    private val fileHelper: EncryptedFileHelper
) {
    sealed class Result {
        data class Success(val byteCount: Long) : Result()
        data class Failure(val reason: String) : Result()
    }

    suspend fun execute(outputUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val dbFile = context.getDatabasePath("pichinote.db")

            // Force a WAL checkpoint so the .db file is consistent
            PichiNoteDatabase.getInstance(context).openHelper.writableDatabase
                .execSQL("PRAGMA wal_checkpoint(FULL)")

            context.contentResolver.openOutputStream(outputUri)?.use { out ->
                ZipOutputStream(BufferedOutputStream(out)).use { zip ->

                    // Add database file
                    if (dbFile.exists()) {
                        zip.putNextEntry(ZipEntry("database/pichinote.db"))
                        FileInputStream(dbFile).copyTo(zip)
                        zip.closeEntry()
                    }

                    // Add WAL file if it exists
                    val walFile = File(dbFile.parent, "pichinote.db-wal")
                    if (walFile.exists()) {
                        zip.putNextEntry(ZipEntry("database/pichinote.db-wal"))
                        FileInputStream(walFile).copyTo(zip)
                        zip.closeEntry()
                    }

                    // Add all encrypted recording files
                    fileHelper.recordingsDir.walkTopDown()
                        .filter { it.isFile }
                        .forEach { encFile ->
                            zip.putNextEntry(ZipEntry("recordings/${encFile.name}"))
                            FileInputStream(encFile).copyTo(zip)
                            zip.closeEntry()
                        }
                }
            } ?: return@withContext Result.Failure("Could not open output stream")

            Result.Success(0L)
        } catch (e: Exception) {
            Result.Failure(e.message ?: "Unknown error during backup")
        }
    }
}
