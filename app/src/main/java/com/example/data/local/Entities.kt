package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AccountStatus {
    ACTIVE,
    STANDBY,
    LOW_QUOTA,
    EXHAUSTED,
    PAUSED,
    INVALID_KEY
}

enum class MessageRole {
    USER,
    ASSISTANT,
    SWITCH_EVENT
}

@Entity(tableName = "api_accounts")
data class ApiAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val encryptedApiKey: String,
    val maskedKey: String,
    val priority: Int,
    val status: AccountStatus = AccountStatus.STANDBY,
    val preferredModel: String = DEFAULT_CLAUDE_MODEL,
    val tokenBudget: Long = 100_000L,
    val tokensUsedTotal: Long = 0L,
    val tokensRemainingEstimate: Long = 100_000L,
    val requestsRemaining: Int? = null,
    val cooldownUntilEpochMs: Long? = null,
    val lastError: String? = null,
    val lastUsedAtMs: Long? = null,
    val createdAtMs: Long = System.currentTimeMillis()
) {
    val remainingRatio: Float
        get() = if (tokenBudget <= 0L) 0f
        else (tokensRemainingEstimate.toFloat() / tokenBudget.toFloat()).coerceIn(0f, 1f)

    companion object {
        const val DEFAULT_CLAUDE_MODEL = "claude-sonnet-4-20250514"
    }
}

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val model: String = ApiAccountEntity.DEFAULT_CLAUDE_MODEL,
    val systemPrompt: String = "",
    val activeAccountLabel: String = "",
    val totalTokensUsed: Long = 0L,
    val switchCount: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis(),
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "chat_messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["conversationId"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val role: MessageRole,
    val content: String,
    val accountLabel: String? = null,
    val inputTokens: Int = 0,
    val outputTokens: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "rotation_events")
data class RotationEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromAccountLabel: String,
    val toAccountLabel: String,
    val reason: String,
    val conversationId: Long? = null,
    val isAutomatic: Boolean = true,
    val timestampMs: Long = System.currentTimeMillis()
)
