package com.pichipie.pichinote.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.pichipie.pichinote.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        Recording::class,
        Category::class,
        Tag::class,
        RecordingTag::class
    ],
    version = 1,
    exportSchema = true
)
abstract class PichiNoteDatabase : RoomDatabase() {

    abstract fun recordingDao(): RecordingDao
    abstract fun categoryDao(): CategoryDao
    abstract fun tagDao(): TagDao

    companion object {
        private const val DATABASE_NAME = "pichinote.db"

        @Volatile
        private var INSTANCE: PichiNoteDatabase? = null

        fun getInstance(context: Context): PichiNoteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): PichiNoteDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                PichiNoteDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Seed default categories on first creation
                        INSTANCE?.let { database ->
                            CoroutineScope(Dispatchers.IO).launch {
                                database.categoryDao().insertAll(DefaultCategories.all())
                            }
                        }
                    }
                })
                .fallbackToDestructiveMigration() // acceptable for v1 — backup before migration
                .build()
        }
    }
}
