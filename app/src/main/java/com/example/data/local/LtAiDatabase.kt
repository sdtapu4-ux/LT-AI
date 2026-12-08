package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        DocumentEntity::class,
        MemoryEntity::class,
        ModelEntity::class,
        UsageRecordEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LtAiDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun documentDao(): DocumentDao
    abstract fun memoryDao(): MemoryDao
    abstract fun modelDao(): ModelDao
    abstract fun usageDao(): UsageDao

    companion object {
        @Volatile
        private var INSTANCE: LtAiDatabase? = null

        fun getInstance(context: Context): LtAiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LtAiDatabase::class.java,
                    "lt_ai_database.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
