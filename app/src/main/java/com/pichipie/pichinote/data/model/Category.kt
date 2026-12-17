package com.pichipie.pichinote.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/** A category to organise recordings (e.g. "💭 Thoughts", "💡 Ideas"). */
@Entity(tableName = "categories")
data class Category(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val emoji: String = "📁",
    /** Hex colour string, e.g. "#7B6FCC" */
    val color: String = "#7B6FCC",
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

/** Predefined default categories seeded on first launch. */
object DefaultCategories {
    fun all(): List<Category> = listOf(
        Category(id = "cat_thoughts",  name = "Thoughts",      emoji = "💭", color = "#7B6FCC", isDefault = true, sortOrder = 0),
        Category(id = "cat_ideas",     name = "Ideas",         emoji = "💡", color = "#F59E0B", isDefault = true, sortOrder = 1),
        Category(id = "cat_learning",  name = "Learning",      emoji = "📚", color = "#3B82F6", isDefault = true, sortOrder = 2),
        Category(id = "cat_work",      name = "Work",          emoji = "💼", color = "#6366F1", isDefault = true, sortOrder = 3),
        Category(id = "cat_todo",      name = "To Do",         emoji = "📝", color = "#10B981", isDefault = true, sortOrder = 4),
        Category(id = "cat_goals",     name = "Goals",         emoji = "🎯", color = "#EF4444", isDefault = true, sortOrder = 5),
        Category(id = "cat_personal",  name = "Personal",      emoji = "📔", color = "#EC4899", isDefault = true, sortOrder = 6),
        Category(id = "cat_journal",   name = "Voice Journal", emoji = "🎙️", color = "#8B5CF6", isDefault = true, sortOrder = 7),
    )
}
