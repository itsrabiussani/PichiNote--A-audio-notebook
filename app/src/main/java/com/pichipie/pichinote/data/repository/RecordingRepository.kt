package com.pichipie.pichinote.data.repository

import com.pichipie.pichinote.data.crypto.EncryptedFileHelper
import com.pichipie.pichinote.data.db.RecordingDao
import com.pichipie.pichinote.data.db.TagDao
import com.pichipie.pichinote.data.model.Recording
import com.pichipie.pichinote.data.model.RecordingTag
import com.pichipie.pichinote.data.model.RecordingWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

/** Single source of truth for all recording operations. */
class RecordingRepository(
    private val recordingDao: RecordingDao,
    private val tagDao: TagDao,
    private val fileHelper: EncryptedFileHelper
) {
    // ── Observe ────────────────────────────────────────────────────────────────

    fun observeAll(): Flow<List<RecordingWithDetails>> = recordingDao.observeAll()
    fun observeFavorites(): Flow<List<RecordingWithDetails>> = recordingDao.observeFavorites()
    fun observeArchived(): Flow<List<RecordingWithDetails>> = recordingDao.observeArchived()
    fun observeByCategory(categoryId: String): Flow<List<RecordingWithDetails>> =
        recordingDao.observeByCategory(categoryId)
    fun observeById(id: String): Flow<RecordingWithDetails?> = recordingDao.observeById(id)
    fun observeTotalSize(): Flow<Long?> = recordingDao.observeTotalSize()
    fun observeCount(): Flow<Int> = recordingDao.observeCount()

    fun observeSorted(sort: SortOrder): Flow<List<RecordingWithDetails>> = when (sort) {
        SortOrder.NEWEST          -> recordingDao.observeAll()
        SortOrder.OLDEST          -> recordingDao.observeAllOldestFirst()
        SortOrder.LONGEST         -> recordingDao.observeAllLongestFirst()
        SortOrder.SHORTEST        -> recordingDao.observeAllShortestFirst()
        SortOrder.LARGEST         -> recordingDao.observeAllLargestFirst()
        SortOrder.RECENTLY_MODIFIED -> recordingDao.observeAllRecentlyModified()
    }

    // ── Search ────────────────────────────────────────────────────────────────

    fun search(query: String): Flow<List<RecordingWithDetails>> = recordingDao.search(query)

    // ── Write ─────────────────────────────────────────────────────────────────

    suspend fun save(recording: Recording): Unit = withContext(Dispatchers.IO) {
        recordingDao.insert(recording)
    }

    suspend fun update(recording: Recording): Unit = withContext(Dispatchers.IO) {
        recordingDao.update(recording.copy(modifiedAt = System.currentTimeMillis()))
    }

    suspend fun setFavorite(id: String, favorite: Boolean) = withContext(Dispatchers.IO) {
        val r = recordingDao.getById(id)?.recording ?: return@withContext
        recordingDao.update(r.copy(isFavorite = favorite, modifiedAt = System.currentTimeMillis()))
    }

    suspend fun setArchived(id: String, archived: Boolean) = withContext(Dispatchers.IO) {
        val r = recordingDao.getById(id)?.recording ?: return@withContext
        recordingDao.update(r.copy(isArchived = archived, modifiedAt = System.currentTimeMillis()))
    }

    /**
     * Permanently deletes a recording: removes DB row AND the encrypted file on disk.
     * This is irreversible.
     */
    suspend fun delete(recording: Recording): Unit = withContext(Dispatchers.IO) {
        // Delete encrypted audio file from disk
        val file = File(recording.filePath)
        if (file.exists()) file.delete()
        // Remove DB row (cascade deletes recording_tags)
        recordingDao.deleteById(recording.id)
    }

    // ── Tags ──────────────────────────────────────────────────────────────────

    suspend fun setTagsForRecording(recordingId: String, tagIds: List<String>) =
        withContext(Dispatchers.IO) {
            tagDao.deleteTagsForRecording(recordingId)
            tagIds.forEach { tagId ->
                tagDao.insertRecordingTag(RecordingTag(recordingId, tagId))
            }
        }

    // ── Storage ───────────────────────────────────────────────────────────────

    suspend fun getAllSortedBySize(): List<Recording> = withContext(Dispatchers.IO) {
        recordingDao.getAllSortedBySize()
    }

    suspend fun getAll(): List<Recording> = withContext(Dispatchers.IO) {
        recordingDao.getAll()
    }
}

enum class SortOrder {
    NEWEST, OLDEST, LONGEST, SHORTEST, LARGEST, RECENTLY_MODIFIED
}
