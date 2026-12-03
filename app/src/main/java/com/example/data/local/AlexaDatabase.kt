package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ChatMessageEntity::class,
        NoteEntity::class,
        ReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AlexaDatabase : RoomDatabase() {
    abstract fun alexaDao(): AlexaDao

    companion object {
        @Volatile
        private var INSTANCE: AlexaDatabase? = null

        fun getDatabase(context: Context): AlexaDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AlexaDatabase::class.java,
                    "alexa_assistant_db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
