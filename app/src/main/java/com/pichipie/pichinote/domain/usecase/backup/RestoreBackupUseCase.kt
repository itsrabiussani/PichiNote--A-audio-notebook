package com.pichipie.pichinote.domain.usecase.backup

import android.content.Context
import android.net.Uri
import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.*
import java.util.zip.ZipInputStream

/**
 * Restores a PichiNote backup from a user-selected [Uri].
 *
 * WARNING: This will OVERWRITE the existing database and recordings.
 * The user must confirm before calling [execute].
 */
class RestoreBackupUseCase(
    private val context: Context,
    private val fileHelper: EncryptedFileHelper
) {
    sealed class Result {
        object Success : Result()
        data class Failure(val reason: String) : Result()
    }

    suspend fun execute(inputUri: Uri): Result = withContext(Dispatchers.IO) {
        try {
            val dbDir = context.getDatabasePath("pichinote.db").parentFile
                ?: return@withContext Result.Failure("Cannot locate database directory")

            context.contentResolver.openInputStream(inputUri)?.use { inp ->
                ZipInputStream(BufferedInputStream(inp)).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        when {
                            name.startsWith("database/") -> {
                                val fileName = name.removePrefix("database/")
                                val destFile = File(dbDir, fileName)
                                FileOutputStream(destFile).use { zip.copyTo(it) }
                            }
                            name.startsWith("recordings/") -> {
                                val fileName = name.removePrefix("recordings/")
                                val destFile = File(fileHelper.recordingsDir, fileName)
                                FileOutputStream(destFile).use { zip.copyTo(it) }
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: return@withContext Result.Failure("Could not open backup file")

            Result.Success
        } catch (e: Exception) {
            Result.Failure(e.message ?: "Unknown error during restore")
        }
    }
}
