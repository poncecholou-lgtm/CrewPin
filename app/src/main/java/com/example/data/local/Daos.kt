package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ApiAccountDao {
    @Query("SELECT * FROM api_accounts ORDER BY priority ASC, id ASC")
    fun observeAll(): Flow<List<ApiAccountEntity>>

    @Query("SELECT * FROM api_accounts ORDER BY priority ASC, id ASC")
    suspend fun getAllOnce(): List<ApiAccountEntity>

    @Query("SELECT * FROM api_accounts WHERE id = :id")
    suspend fun getById(id: Long): ApiAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: ApiAccountEntity): Long

    @Update
    suspend fun update(account: ApiAccountEntity)

    @Update
    suspend fun updateAll(accounts: List<ApiAccountEntity>)

    @Query("DELETE FROM api_accounts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE id = :id")
    suspend fun getById(id: Long): ConversationEntity?

    @Query("SELECT * FROM conversations WHERE id = :id")
    fun observeById(id: Long): Flow<ConversationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: ConversationEntity): Long

    @Update
    suspend fun update(conversation: ConversationEntity)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversationId = :conversationId ORDER BY timestampMs ASC, id ASC")
    suspend fun getMessagesOnce(conversationId: Long): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long
}

@Dao
interface RotationEventDao {
    @Query("SELECT * FROM rotation_events ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<RotationEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: RotationEventEntity): Long

    @Query("DELETE FROM rotation_events")
    suspend fun clearAll()
}
