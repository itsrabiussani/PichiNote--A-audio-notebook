package com.pichipie.pichinote.data.db

import androidx.room.*
import com.pichipie.pichinote.data.model.RecordingTag
import com.pichipie.pichinote.data.model.Tag
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tag: Tag)

    @Update
    suspend fun update(tag: Tag)

    @Delete
    suspend fun delete(tag: Tag)

    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM tags ORDER BY name ASC")
    suspend fun getAll(): List<Tag>

    @Query("SELECT * FROM tags WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): Tag?

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Tag?

    // ── RecordingTag join table ───────────────────────────────────────────────

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRecordingTag(recordingTag: RecordingTag)

    @Delete
    suspend fun deleteRecordingTag(recordingTag: RecordingTag)

    @Query("DELETE FROM recording_tags WHERE recordingId = :recordingId")
    suspend fun deleteTagsForRecording(recordingId: String)

    @Query("""
        SELECT t.* FROM tags t
        INNER JOIN recording_tags rt ON t.id = rt.tagId
        WHERE rt.recordingId = :recordingId
    """)
    fun observeTagsForRecording(recordingId: String): Flow<List<Tag>>

    @Query("SELECT * FROM recording_tags")
    suspend fun getAllRecordingTags(): List<RecordingTag>
}
