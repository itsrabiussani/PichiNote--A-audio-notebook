package com.pichipie.pichinote.data.db

import androidx.room.*
import com.pichipie.pichinote.data.model.Recording
import com.pichipie.pichinote.data.model.RecordingWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface RecordingDao {

    // ── Insert / Update / Delete ─────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(recording: Recording)

    @Update
    suspend fun update(recording: Recording)

    @Delete
    suspend fun delete(recording: Recording)

    @Query("DELETE FROM recordings WHERE id = :id")
    suspend fun deleteById(id: String)

    // ── Queries ──────────────────────────────────────────────────────────────

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<RecordingWithDetails?>

    @Transaction
    @Query("SELECT * FROM recordings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RecordingWithDetails?

    @Transaction
    @Query("SELECT * FROM recordings WHERE isFavorite = 1 AND isArchived = 0 ORDER BY createdAt DESC")
    fun observeFavorites(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun observeArchived(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE categoryId = :categoryId AND isArchived = 0 ORDER BY createdAt DESC")
    fun observeByCategory(categoryId: String): Flow<List<RecordingWithDetails>>

    // ── Search (LIKE-based full-text on title, notes, transcript) ────────────

    @Transaction
    @Query("""
        SELECT * FROM recordings
        WHERE isArchived = 0
          AND (
            title     LIKE '%' || :query || '%' OR
            notes     LIKE '%' || :query || '%' OR
            transcript LIKE '%' || :query || '%'
          )
        ORDER BY createdAt DESC
    """)
    fun search(query: String): Flow<List<RecordingWithDetails>>

    // ── Sorted variants ──────────────────────────────────────────────────────

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeAllOldestFirst(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY durationMs DESC")
    fun observeAllLongestFirst(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY durationMs ASC")
    fun observeAllShortestFirst(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY fileSizeBytes DESC")
    fun observeAllLargestFirst(): Flow<List<RecordingWithDetails>>

    @Transaction
    @Query("SELECT * FROM recordings WHERE isArchived = 0 ORDER BY modifiedAt DESC")
    fun observeAllRecentlyModified(): Flow<List<RecordingWithDetails>>

    // ── Storage stats ────────────────────────────────────────────────────────

    @Query("SELECT SUM(fileSizeBytes) FROM recordings")
    fun observeTotalSize(): Flow<Long?>

    @Query("SELECT COUNT(*) FROM recordings WHERE isArchived = 0")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM recordings ORDER BY fileSizeBytes DESC")
    suspend fun getAllSortedBySize(): List<Recording>

    // ── Backup ───────────────────────────────────────────────────────────────

    @Query("SELECT * FROM recordings")
    suspend fun getAll(): List<Recording>
}
