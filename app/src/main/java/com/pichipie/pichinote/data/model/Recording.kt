package com.pichipie.pichinote.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Core recording entity stored in Room.
 *
 * Audio content is stored encrypted on disk at [filePath].
 * The transcript and notes fields may contain sensitive text and are
 * stored in the database (protected by the device lock screen / App Lock).
 *
 * KEY LOSS WARNING: If the Android Keystore key is lost (e.g. after a
 * factory reset without a PichiNote backup), the encrypted audio files
 * at [filePath] become permanently unrecoverable. This is clearly
 * communicated to the user in the UI.
 */
@Entity(
    tableName = "recordings",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("createdAt"), Index("isFavorite"), Index("isArchived")]
)
data class Recording(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    /** User-visible title. Default is generated from date/time. */
    val title: String,

    /**
     * Absolute path to the encrypted audio file inside app internal storage.
     * Format: /data/data/com.pichipie.pichinote/files/recordings/<id>.enc
     */
    val filePath: String,

    /** Unix timestamp (ms) when the recording was created. */
    val createdAt: Long = System.currentTimeMillis(),

    /** Unix timestamp (ms) when the metadata was last modified. */
    val modifiedAt: Long = System.currentTimeMillis(),

    /** Duration of the recording in milliseconds. */
    val durationMs: Long = 0L,

    /** Size of the encrypted file on disk in bytes. */
    val fileSizeBytes: Long = 0L,

    /** Audio format string, e.g. "m4a", "wav" */
    val audioFormat: String = "m4a",

    /** Sample rate in Hz, e.g. 44100 */
    val sampleRate: Int = 44100,

    /** Encoding bit rate in bps, e.g. 128000 */
    val bitRate: Int = 128_000,

    /** Number of audio channels: 1=mono, 2=stereo */
    val channels: Int = 1,

    /** Foreign key referencing [Category.id]. Null if uncategorized. */
    val categoryId: String? = null,

    /** Whether the user has starred this recording. */
    val isFavorite: Boolean = false,

    /** Whether the recording is archived (hidden from main list). */
    val isArchived: Boolean = false,

    /**
     * Optional transcript text. Populated by on-device transcription only.
     * Stored as plain text in the database; database is protected by
     * device encryption and App Lock.
     */
    val transcript: String? = null,

    /** Optional user notes. */
    val notes: String? = null,

    /** Name of the [AudioQuality] preset used for this recording. */
    val qualityPreset: String = "STANDARD",

    /** Waveform amplitude data serialized as comma-separated floats (0.0–1.0). */
    val waveformData: String? = null
)
