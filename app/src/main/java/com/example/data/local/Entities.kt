package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ApiProvider(
    val displayName: String,
    val badge: String,
    val keyPlaceholder: String,
    val keyHelp: String,
    val defaultModel: String,
    val isFreeTierFriendly: Boolean
) {
    OPENROUTER(
        displayName = "OpenRouter (Free)",
        badge = "OPENROUTER",
        keyPlaceholder = "sk-or-v1-...",
        keyHelp = "Get a free key at openrouter.ai/keys (no card needed).",
        defaultModel = "openrouter/free",
        isFreeTierFriendly = true
    ),
    GEMINI(
        displayName = "Gemini (Free)",
        badge = "GEMINI",
        keyPlaceholder = "AIza...",
        keyHelp = "Get a free key at aistudio.google.com/apikey (no card needed).",
        defaultModel = "gemini-3.8-flash",
        isFreeTierFriendly = true
    ),
    ANTHROPIC(
        displayName = "Claude",
        badge = "CLAUDE",
        keyPlaceholder = "sk-ant-api03-...",
        keyHelp = "Requires a Claude API key from console.anthropic.com (prepaid credits).",
        defaultModel = "claude-sonnet-4-20250514",
        isFreeTierFriendly = false
    )
}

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
    val createdAtMs: Long = System.currentTimeMillis(),
    val provider: ApiProvider = ApiProvider.ANTHROPIC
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
