package com.pichipie.pichinote.data.model

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

/** A [Recording] with its associated [Category] and [Tag]s resolved. */
data class RecordingWithDetails(
    @Embedded val recording: Recording,

    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: Category?,

    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = RecordingTag::class,
            parentColumn = "recordingId",
            entityColumn = "tagId"
        )
    )
    val tags: List<Tag>
)
