package com.pichipie.pichinote.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/** A user-defined tag that can be applied to multiple recordings. */
@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val color: String = "#7B6FCC"
)
