package com.hermeslocal.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ConversationEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class HermesLocalDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun chatMessageDao(): ChatMessageDao

    companion object {
        @Volatile private var instance: HermesLocalDatabase? = null

        fun getInstance(context: Context): HermesLocalDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HermesLocalDatabase::class.java,
                    "hermes-local.db",
                ).build().also { instance = it }
            }
    }
}
