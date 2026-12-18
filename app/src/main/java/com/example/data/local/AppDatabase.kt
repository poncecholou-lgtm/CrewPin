package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class RelayKeyConverters {
    @TypeConverter
    fun fromAccountStatus(value: AccountStatus): String = value.name

    @TypeConverter
    fun toAccountStatus(value: String): AccountStatus =
        runCatching { AccountStatus.valueOf(value) }.getOrDefault(AccountStatus.STANDBY)

    @TypeConverter
    fun fromMessageRole(value: MessageRole): String = value.name

    @TypeConverter
    fun toMessageRole(value: String): MessageRole =
        runCatching { MessageRole.valueOf(value) }.getOrDefault(MessageRole.USER)
}

@Database(
    entities = [
        ApiAccountEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        RotationEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(RelayKeyConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun apiAccountDao(): ApiAccountDao
    abstract fun conversationDao(): ConversationDao
    abstract fun rotationEventDao(): RotationEventDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "relaykey.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
