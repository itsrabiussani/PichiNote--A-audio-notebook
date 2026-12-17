package com.pichipie.pichinote.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/** Join table for the many-to-many relationship between [Recording] and [Tag]. */
@Entity(
    tableName = "recording_tags",
    primaryKeys = ["recordingId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = Recording::class,
            parentColumns = ["id"],
            childColumns = ["recordingId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Tag::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("recordingId"), Index("tagId")]
)
data class RecordingTag(
    val recordingId: String,
    val tagId: String
)
