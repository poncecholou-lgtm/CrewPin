package com.example.data.repository

import com.example.data.crypto.KeyProtector
import com.example.data.local.AccountStatus
import com.example.data.local.ApiAccountDao
import com.example.data.local.ApiAccountEntity
import com.example.data.local.ApiProvider
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationDao
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageRole
import com.example.data.local.RotationEventDao
import com.example.data.local.RotationEventEntity
import com.example.data.prefs.MonitorPreferencesRepository
import com.example.data.prefs.MonitorSettings
import com.example.data.remote.ClaudeApiMessage
import com.example.data.remote.ClaudeCallResult
import com.example.data.remote.ClaudeGateway
import com.example.data.remote.ClaudeMessageRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface NotificationBridge {
    fun refreshDashboard()
    fun notifyRotation(fromLabel: String, toLabel: String, reason: String, isAutomatic: Boolean)
    fun notifyLowQuota(accountLabel: String, percentRemaining: Int, tokensRemaining: Long)
    fun notifyAllExhausted(lastAccountLabel: String, reason: String)
}

object NoOpNotificationBridge : NotificationBridge {
    override fun refreshDashboard() = Unit
    override fun notifyRotation(fromLabel: String, toLabel: String, reason: String, isAutomatic: Boolean) = Unit
    override fun notifyLowQuota(accountLabel: String, percentRemaining: Int, tokensRemaining: Long) = Unit
    override fun notifyAllExhausted(lastAccountLabel: String, reason: String) = Unit
}

sealed class SendMessageOutcome {
    data class Success(
        val usedAccountLabel: String,
        val rotatedFromLabel: String? = null,
        val tokensUsed: Int = 0
    ) : SendMessageOutcome()

    data class AllExhausted(val message: String) : SendMessageOutcome()
    data class Error(val message: String) : SendMessageOutcome()
}

sealed class VerifyKeyOutcome {
    data class Valid(val accountLabel: String, val remainingTokens: Long?) : VerifyKeyOutcome()
    data class RotatedOrExhausted(val message: String) : VerifyKeyOutcome()
    data class Invalid(val message: String) : VerifyKeyOutcome()
}

class RelayKeyRepository(
    private val accountDao: ApiAccountDao,
    private val conversationDao: ConversationDao,
    private val rotationEventDao: RotationEventDao,
    private val prefsRepo: MonitorPreferencesRepository,
    private val keyProtector: KeyProtector,
    private val claudeGateway: ClaudeGateway,
    var notificationBridge: NotificationBridge = NoOpNotificationBridge
) {
    private val rotationMutex = Mutex()

    val accounts: Flow<List<ApiAccountEntity>> = accountDao.observeAll()
    val conversations: Flow<List<ConversationEntity>> = conversationDao.observeAll()
    val rotationEvents: Flow<List<RotationEventEntity>> = rotationEventDao.observeRecent(50)
    val settings: Flow<MonitorSettings> = prefsRepo.settings

    fun observeConversation(conversationId: Long): Flow<ConversationEntity?> =
        conversationDao.observeById(conversationId)

    fun observeMessages(conversationId: Long): Flow<List<ChatMessageEntity>> =
        conversationDao.observeMessages(conversationId)

    suspend fun updateSettings(transform: (MonitorSettings) -> MonitorSettings) {
        prefsRepo.update(transform)
        notificationBridge.refreshDashboard()
    }

    suspend fun addAccount(
        label: String,
        rawApiKey: String,
        preferredModel: String,
        tokenBudget: Long,
        provider: ApiProvider = ApiProvider.ANTHROPIC
    ): Long = rotationMutex.withLock {
        val existing = accountDao.getAllOnce()
        val hasActive = existing.any { it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA }
        val nextPriority = (existing.maxOfOrNull { it.priority } ?: -1) + 1
        val sanitizedBudget = tokenBudget.coerceAtLeast(1_000L)
        val id = accountDao.insert(
            ApiAccountEntity(
                label = label.trim().ifBlank { "${provider.displayName} Key ${nextPriority + 1}" },
                encryptedApiKey = keyProtector.encrypt(rawApiKey.trim()),
                maskedKey = keyProtector.maskKey(rawApiKey),
                priority = nextPriority,
                status = if (hasActive) AccountStatus.STANDBY else AccountStatus.ACTIVE,
                preferredModel = preferredModel.ifBlank { provider.defaultModel },
                tokenBudget = sanitizedBudget,
                tokensRemainingEstimate = sanitizedBudget,
                provider = provider
            )
        )
        notificationBridge.refreshDashboard()
        id
    }

    suspend fun updateAccountDetails(
        accountId: Long,
        label: String,
        newRawApiKey: String?,
        preferredModel: String,
        tokenBudget: Long,
        provider: ApiProvider? = null
    ) = rotationMutex.withLock {
        val current = accountDao.getById(accountId) ?: return@withLock
        val sanitizedBudget = tokenBudget.coerceAtLeast(1_000L)
        val resolvedProvider = provider ?: current.provider
        val updated = current.copy(
            label = label.trim().ifBlank { current.label },
            encryptedApiKey = if (!newRawApiKey.isNullOrBlank()) keyProtector.encrypt(newRawApiKey.trim()) else current.encryptedApiKey,
            maskedKey = if (!newRawApiKey.isNullOrBlank()) keyProtector.maskKey(newRawApiKey) else current.maskedKey,
            preferredModel = preferredModel.ifBlank { resolvedProvider.defaultModel },
            tokenBudget = sanitizedBudget,
            tokensRemainingEstimate = current.tokensRemainingEstimate.coerceAtMost(sanitizedBudget),
            status = if (!newRawApiKey.isNullOrBlank() && current.status == AccountStatus.INVALID_KEY) AccountStatus.STANDBY else current.status,
            lastError = if (!newRawApiKey.isNullOrBlank()) null else current.lastError,
            provider = resolvedProvider
        )
        accountDao.update(updated)
        notificationBridge.refreshDashboard()
    }

    suspend fun deleteAccount(accountId: Long) = rotationMutex.withLock {
        val all = accountDao.getAllOnce()
        val target = all.find { it.id == accountId } ?: return@withLock
        val wasActive = target.status == AccountStatus.ACTIVE || target.status == AccountStatus.LOW_QUOTA
        accountDao.deleteById(accountId)
        if (wasActive) {
            val remaining = accountDao.getAllOnce()
            val next = remaining.firstOrNull { isEligibleBackup(it) }
            if (next != null) {
                accountDao.update(next.copy(status = AccountStatus.ACTIVE))
            }
        }
        notificationBridge.refreshDashboard()
    }

    suspend fun setActiveAccount(accountId: Long) = rotationMutex.withLock {
        val all = accountDao.getAllOnce()
        val target = all.find { it.id == accountId } ?: return@withLock
        val currentActive = all.find { it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA }
        val updated = all.map { acct ->
            when {
                acct.id == accountId -> acct.copy(
                    status = AccountStatus.ACTIVE,
                    cooldownUntilEpochMs = null,
                    lastError = null
                )
                acct.status == AccountStatus.ACTIVE || acct.status == AccountStatus.LOW_QUOTA ->
                    acct.copy(status = AccountStatus.STANDBY)
                else -> acct
            }
        }
        accountDao.updateAll(updated)
        if (currentActive != null && currentActive.id != target.id) {
            rotationEventDao.insert(
                RotationEventEntity(
                    fromAccountLabel = currentActive.label,
                    toAccountLabel = target.label,
                    reason = "Manual account switch",
                    isAutomatic = false
                )
            )
            notificationBridge.notifyRotation(
                fromLabel = currentActive.label,
                toLabel = target.label,
                reason = "Manual switch",
                isAutomatic = false
            )
        }
        notificationBridge.refreshDashboard()
    }

    suspend fun togglePauseAccount(accountId: Long) = rotationMutex.withLock {
        val acct = accountDao.getById(accountId) ?: return@withLock
        if (acct.status == AccountStatus.PAUSED) {
            accountDao.update(acct.copy(status = AccountStatus.STANDBY))
        } else {
            val wasActive = acct.status == AccountStatus.ACTIVE || acct.status == AccountStatus.LOW_QUOTA
            accountDao.update(acct.copy(status = AccountStatus.PAUSED))
            if (wasActive) {
                val next = accountDao.getAllOnce().firstOrNull { isEligibleBackup(it) }
                if (next != null) {
                    accountDao.update(next.copy(status = AccountStatus.ACTIVE))
                }
            }
        }
        notificationBridge.refreshDashboard()
    }

    suspend fun resetAccountQuota(accountId: Long) = rotationMutex.withLock {
        val all = accountDao.getAllOnce()
        val acct = all.find { it.id == accountId } ?: return@withLock
        val hasActive = all.any { it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA }
        accountDao.update(
            acct.copy(
                status = if (hasActive) AccountStatus.STANDBY else AccountStatus.ACTIVE,
                tokensRemainingEstimate = acct.tokenBudget,
                cooldownUntilEpochMs = null,
                lastError = null
            )
        )
        notificationBridge.refreshDashboard()
    }

    suspend fun movePriority(accountId: Long, moveUp: Boolean) = rotationMutex.withLock {
        val all = accountDao.getAllOnce().sortedBy { it.priority }.toMutableList()
        val idx = all.indexOfFirst { it.id == accountId }
        if (idx == -1) return@withLock
        val swapIdx = if (moveUp) idx - 1 else idx + 1
        if (swapIdx !in all.indices) return@withLock
        val temp = all[idx]
        all[idx] = all[swapIdx]
        all[swapIdx] = temp
        val reindexed = all.mapIndexed { index, entity -> entity.copy(priority = index) }
        accountDao.updateAll(reindexed)
        notificationBridge.refreshDashboard()
    }

    suspend fun rotateToNextBackup(
        reason: String = "Quick switch from notification dashboard",
        isAutomatic: Boolean = false,
        conversationId: Long? = null
    ): ApiAccountEntity? = rotationMutex.withLock {
        recoverExpiredCooldownsLocked()
        val all = accountDao.getAllOnce().sortedBy { it.priority }
        val currentActive = all.firstOrNull { it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA }
        val candidates = all.filter { it.id != currentActive?.id && isEligibleBackup(it) }
        val next = candidates.firstOrNull() ?: return@withLock null

        val updated = all.map { acct ->
            when {
                acct.id == next.id -> acct.copy(status = AccountStatus.ACTIVE)
                acct.id == currentActive?.id -> acct.copy(
                    status = if (isAutomatic) AccountStatus.EXHAUSTED else AccountStatus.STANDBY
                )
                else -> acct
            }
        }
        accountDao.updateAll(updated)

        val fromLabel = currentActive?.label ?: "None"
        rotationEventDao.insert(
            RotationEventEntity(
                fromAccountLabel = fromLabel,
                toAccountLabel = next.label,
                reason = reason,
                conversationId = conversationId,
                isAutomatic = isAutomatic
            )
        )
        notificationBridge.notifyRotation(
            fromLabel = fromLabel,
            toLabel = next.label,
            reason = reason,
            isAutomatic = isAutomatic
        )
        notificationBridge.refreshDashboard()
        next.copy(status = AccountStatus.ACTIVE)
    }

    suspend fun verifyAccountKey(accountId: Long): VerifyKeyOutcome {
        val acct = accountDao.getById(accountId) ?: return VerifyKeyOutcome.Invalid("Account not found")
        val rawKey = keyProtector.decrypt(acct.encryptedApiKey)
        val result = claudeGateway.sendMessageForProvider(
            provider = acct.provider,
            apiKey = rawKey,
            request = ClaudeMessageRequest(
                model = acct.preferredModel.ifBlank { acct.provider.defaultModel },
                maxTokens = 8,
                messages = listOf(ClaudeApiMessage(role = "user", content = "ping"))
            )
        )
        return when (result) {
            is ClaudeCallResult.Success -> {
                val updatedRemaining = result.telemetry.tokensRemaining ?: acct.tokensRemainingEstimate
                val updatedBudget = result.telemetry.tokensLimit?.coerceAtLeast(acct.tokenBudget) ?: acct.tokenBudget
                accountDao.update(
                    acct.copy(
                        tokenBudget = updatedBudget,
                        tokensRemainingEstimate = updatedRemaining,
                        requestsRemaining = result.telemetry.requestsRemaining,
                        lastError = null,
                        lastUsedAtMs = System.currentTimeMillis()
                    )
                )
                notificationBridge.refreshDashboard()
                VerifyKeyOutcome.Valid(acct.label, result.telemetry.tokensRemaining)
            }
            is ClaudeCallResult.Exhausted -> {
                val settings = prefsRepo.settings.first()
                val cooldown = result.telemetry.resetEpochMs
                    ?: (System.currentTimeMillis() + settings.autoResetCooldownMinutes * 60_000L)
                accountDao.update(
                    acct.copy(
                        status = AccountStatus.EXHAUSTED,
                        tokensRemainingEstimate = 0L,
                        cooldownUntilEpochMs = cooldown,
                        lastError = result.reason
                    )
                )
                notificationBridge.refreshDashboard()
                VerifyKeyOutcome.RotatedOrExhausted(result.reason)
            }
            is ClaudeCallResult.InvalidKey -> {
                accountDao.update(
                    acct.copy(
                        status = AccountStatus.INVALID_KEY,
                        lastError = result.reason
                    )
                )
                notificationBridge.refreshDashboard()
                VerifyKeyOutcome.Invalid(result.reason)
            }
            is ClaudeCallResult.Failure -> VerifyKeyOutcome.Invalid(result.message)
        }
    }

    suspend fun createConversation(
        title: String = "New Chat",
        model: String = "",
        systemPrompt: String = ""
    ): Long {
        val activeAccount = accountDao.getAllOnce()
            .firstOrNull { it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA }
        val resolvedModel = model.ifBlank {
            activeAccount?.preferredModel ?: ApiProvider.OPENROUTER.defaultModel
        }
        return conversationDao.insert(
            ConversationEntity(
                title = title,
                model = resolvedModel,
                systemPrompt = systemPrompt,
                activeAccountLabel = activeAccount?.label.orEmpty()
            )
        )
    }

    suspend fun deleteConversation(conversationId: Long) {
        conversationDao.deleteById(conversationId)
    }

    suspend fun updateConversationModel(conversationId: Long, model: String) {
        val conv = conversationDao.getById(conversationId) ?: return
        conversationDao.update(conv.copy(model = model, updatedAtMs = System.currentTimeMillis()))
    }

    suspend fun sendMessageWithSeamlessFailover(
        conversationId: Long,
        userMessageText: String
    ): SendMessageOutcome {
        val cleanText = userMessageText.trim()
        if (cleanText.isEmpty()) return SendMessageOutcome.Error("Message cannot be empty")

        val conv = conversationDao.getById(conversationId)
            ?: return SendMessageOutcome.Error("Conversation not found")

        val existingMessages = conversationDao.getMessagesOnce(conversationId)
        val isFirstUserMessage = existingMessages.none { it.role == MessageRole.USER }

        conversationDao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                role = MessageRole.USER,
                content = cleanText
            )
        )

        val updatedTitle = if (isFirstUserMessage && (conv.title == "New Chat" || conv.title == "New Claude Thread")) {
            cleanText.take(36).let { if (cleanText.length > 36) "$it…" else it }
        } else {
            conv.title
        }
        conversationDao.update(
            conv.copy(title = updatedTitle, updatedAtMs = System.currentTimeMillis())
        )

        return executeChatCompletionWithFailover(conversationId)
    }

    suspend fun retryLastMessage(conversationId: Long): SendMessageOutcome {
        return executeChatCompletionWithFailover(conversationId)
    }

    private suspend fun executeChatCompletionWithFailover(conversationId: Long): SendMessageOutcome {
        val conv = conversationDao.getById(conversationId)
            ?: return SendMessageOutcome.Error("Conversation not found")
        val currentSettings = prefsRepo.settings.first()

        val history = buildApiMessages(conversationDao.getMessagesOnce(conversationId))
        if (history.isEmpty()) {
            return SendMessageOutcome.Error("No user prompt to send")
        }

        val initialAccount = pickOrPromoteActiveAccount()
            ?: return SendMessageOutcome.Error("No API keys configured. Add a free OpenRouter, Gemini, or Claude key first.")

        var currentAccount = initialAccount
        var firstFailedLabel: String? = null
        val attemptedIds = mutableSetOf<Long>()

        while (true) {
            attemptedIds.add(currentAccount.id)
            val rawKey = keyProtector.decrypt(currentAccount.encryptedApiKey)
            val modelToUse = if (conv.model.isNotBlank() && modelBelongsToProvider(conv.model, currentAccount.provider)) {
                conv.model
            } else {
                currentAccount.preferredModel.ifBlank { currentAccount.provider.defaultModel }
            }
            val result = claudeGateway.sendMessageForProvider(
                provider = currentAccount.provider,
                apiKey = rawKey,
                request = ClaudeMessageRequest(
                    model = modelToUse,
                    maxTokens = 2048,
                    system = conv.systemPrompt.ifBlank { null },
                    messages = history
                )
            )

            when (result) {
                is ClaudeCallResult.Success -> {
                    val deltaTokens = result.inputTokens + result.outputTokens
                    val nextRemaining = result.telemetry.tokensRemaining
                        ?: (currentAccount.tokensRemainingEstimate - deltaTokens).coerceAtLeast(0L)
                    val nextBudget = result.telemetry.tokensLimit?.coerceAtLeast(currentAccount.tokenBudget)
                        ?: currentAccount.tokenBudget
                    val pctRemaining = if (nextBudget > 0L) ((nextRemaining * 100L) / nextBudget).toInt() else 100

                    val hitLocalBudgetZero = currentSettings.autoRotateEnabled && nextRemaining <= 0L
                    val isLowQuota = pctRemaining <= currentSettings.lowQuotaWarningPercent

                    val updatedAccount = currentAccount.copy(
                        tokenBudget = nextBudget,
                        tokensUsedTotal = currentAccount.tokensUsedTotal + deltaTokens,
                        tokensRemainingEstimate = nextRemaining,
                        requestsRemaining = result.telemetry.requestsRemaining ?: currentAccount.requestsRemaining,
                        lastError = null,
                        lastUsedAtMs = System.currentTimeMillis(),
                        status = if (isLowQuota) AccountStatus.LOW_QUOTA else AccountStatus.ACTIVE
                    )
                    accountDao.update(updatedAccount)

                    conversationDao.insertMessage(
                        ChatMessageEntity(
                            conversationId = conversationId,
                            role = MessageRole.ASSISTANT,
                            content = result.text,
                            accountLabel = currentAccount.label,
                            inputTokens = result.inputTokens,
                            outputTokens = result.outputTokens
                        )
                    )

                    val latestConv = conversationDao.getById(conversationId) ?: conv
                    conversationDao.update(
                        latestConv.copy(
                            activeAccountLabel = currentAccount.label,
                            totalTokensUsed = latestConv.totalTokensUsed + deltaTokens,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )

                    if (isLowQuota && currentSettings.notifyOnLowQuota && !hitLocalBudgetZero) {
                        notificationBridge.notifyLowQuota(
                            accountLabel = currentAccount.label,
                            percentRemaining = pctRemaining,
                            tokensRemaining = nextRemaining
                        )
                    }

                    // Proactive pre-rotation if configured local token budget just hit 0
                    if (hitLocalBudgetZero) {
                        proactivelyRotateAfterDrain(currentAccount, conversationId, currentSettings)
                    } else {
                        notificationBridge.refreshDashboard()
                    }

                    return SendMessageOutcome.Success(
                        usedAccountLabel = currentAccount.label,
                        rotatedFromLabel = firstFailedLabel,
                        tokensUsed = deltaTokens
                    )
                }

                is ClaudeCallResult.Exhausted, is ClaudeCallResult.InvalidKey -> {
                    val isInvalid = result is ClaudeCallResult.InvalidKey
                    val reason = when (result) {
                        is ClaudeCallResult.Exhausted -> result.reason
                        is ClaudeCallResult.InvalidKey -> result.reason
                        else -> "Exhausted"
                    }
                    val resetMs = if (result is ClaudeCallResult.Exhausted) {
                        result.telemetry.resetEpochMs
                            ?: (System.currentTimeMillis() + currentSettings.autoResetCooldownMinutes * 60_000L)
                    } else {
                        null
                    }

                    accountDao.update(
                        currentAccount.copy(
                            status = if (isInvalid) AccountStatus.INVALID_KEY else AccountStatus.EXHAUSTED,
                            tokensRemainingEstimate = if (isInvalid) currentAccount.tokensRemainingEstimate else 0L,
                            cooldownUntilEpochMs = resetMs,
                            lastError = reason
                        )
                    )

                    if (!currentSettings.autoRotateEnabled) {
                        if (currentSettings.notifyOnAllExhausted) {
                            notificationBridge.notifyAllExhausted(currentAccount.label, reason)
                        }
                        notificationBridge.refreshDashboard()
                        return SendMessageOutcome.AllExhausted(
                            "${currentAccount.label} ran out of tokens ($reason), and auto-rotation is paused."
                        )
                    }

                    val backup = findAndPromoteBackup(currentAccount, attemptedIds)
                    if (backup == null) {
                        if (currentSettings.notifyOnAllExhausted) {
                            notificationBridge.notifyAllExhausted(currentAccount.label, reason)
                        }
                        notificationBridge.refreshDashboard()
                        return SendMessageOutcome.AllExhausted(
                            "All backup keys are out of credits or hit limits. Last error from ${currentAccount.label}: $reason"
                        )
                    }

                    if (firstFailedLabel == null) {
                        firstFailedLabel = currentAccount.label
                    }

                    recordSeamlessSwitch(
                        fromAccount = currentAccount,
                        toAccount = backup,
                        reason = reason,
                        conversationId = conversationId,
                        settings = currentSettings
                    )

                    currentAccount = backup
                }

                is ClaudeCallResult.Failure -> {
                    notificationBridge.refreshDashboard()
                    return SendMessageOutcome.Error(result.message)
                }
            }
        }
    }

    private suspend fun proactivelyRotateAfterDrain(
        drainedAccount: ApiAccountEntity,
        conversationId: Long,
        settings: MonitorSettings
    ) = rotationMutex.withLock {
        val all = accountDao.getAllOnce().sortedBy { it.priority }
        val next = all.firstOrNull { it.id != drainedAccount.id && isEligibleBackup(it) }
        if (next != null) {
            val cooldown = System.currentTimeMillis() + settings.autoResetCooldownMinutes * 60_000L
            accountDao.update(
                drainedAccount.copy(
                    status = AccountStatus.EXHAUSTED,
                    cooldownUntilEpochMs = cooldown,
                    lastError = "Local free token budget depleted"
                )
            )
            accountDao.update(next.copy(status = AccountStatus.ACTIVE))
            recordSeamlessSwitch(
                fromAccount = drainedAccount,
                toAccount = next,
                reason = "Local free token budget depleted",
                conversationId = conversationId,
                settings = settings
            )
        } else {
            notificationBridge.refreshDashboard()
        }
    }

    private suspend fun recordSeamlessSwitch(
        fromAccount: ApiAccountEntity,
        toAccount: ApiAccountEntity,
        reason: String,
        conversationId: Long,
        settings: MonitorSettings
    ) {
        rotationEventDao.insert(
            RotationEventEntity(
                fromAccountLabel = fromAccount.label,
                toAccountLabel = toAccount.label,
                reason = reason,
                conversationId = conversationId,
                isAutomatic = true
            )
        )
        conversationDao.insertMessage(
            ChatMessageEntity(
                conversationId = conversationId,
                role = MessageRole.SWITCH_EVENT,
                content = reason,
                accountLabel = "${fromAccount.label} → ${toAccount.label}"
            )
        )
        val latestConv = conversationDao.getById(conversationId)
        if (latestConv != null) {
            conversationDao.update(
                latestConv.copy(
                    activeAccountLabel = toAccount.label,
                    switchCount = latestConv.switchCount + 1,
                    updatedAtMs = System.currentTimeMillis()
                )
            )
        }
        if (settings.notifyOnAutoRotate) {
            notificationBridge.notifyRotation(
                fromLabel = fromAccount.label,
                toLabel = toAccount.label,
                reason = reason,
                isAutomatic = true
            )
        }
        notificationBridge.refreshDashboard()
    }

    private suspend fun pickOrPromoteActiveAccount(): ApiAccountEntity? = rotationMutex.withLock {
        recoverExpiredCooldownsLocked()
        val all = accountDao.getAllOnce().sortedBy { it.priority }
        val active = all.firstOrNull {
            it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA
        }
        if (active != null) return@withLock active

        val next = all.firstOrNull { isEligibleBackup(it) } ?: return@withLock null
        val promoted = next.copy(status = AccountStatus.ACTIVE)
        accountDao.update(promoted)
        promoted
    }

    private suspend fun findAndPromoteBackup(
        exclude: ApiAccountEntity,
        attemptedIds: Set<Long>
    ): ApiAccountEntity? = rotationMutex.withLock {
        recoverExpiredCooldownsLocked()
        val all = accountDao.getAllOnce().sortedBy { it.priority }
        val candidate = all.firstOrNull {
            it.id != exclude.id && !attemptedIds.contains(it.id) && isEligibleBackup(it)
        } ?: return@withLock null

        val promoted = candidate.copy(status = AccountStatus.ACTIVE)
        accountDao.update(promoted)
        promoted
    }

    private suspend fun recoverExpiredCooldownsLocked() {
        val now = System.currentTimeMillis()
        val all = accountDao.getAllOnce()
        val recovered = all.mapNotNull { acct ->
            if (acct.status == AccountStatus.EXHAUSTED &&
                acct.cooldownUntilEpochMs != null &&
                now >= acct.cooldownUntilEpochMs
            ) {
                acct.copy(
                    status = AccountStatus.STANDBY,
                    tokensRemainingEstimate = acct.tokenBudget,
                    cooldownUntilEpochMs = null,
                    lastError = null
                )
            } else {
                null
            }
        }
        if (recovered.isNotEmpty()) {
            accountDao.updateAll(recovered)
        }
    }

    private fun isEligibleBackup(account: ApiAccountEntity): Boolean {
        return account.status == AccountStatus.STANDBY ||
            account.status == AccountStatus.ACTIVE ||
            account.status == AccountStatus.LOW_QUOTA
    }

    private fun modelBelongsToProvider(modelId: String, provider: ApiProvider): Boolean {
        return when (provider) {
            ApiProvider.OPENROUTER -> modelId.contains("/")
            ApiProvider.GEMINI -> modelId.startsWith("gemini-")
            ApiProvider.ANTHROPIC -> modelId.startsWith("claude-")
        }
    }

    private fun buildApiMessages(entities: List<ChatMessageEntity>): List<ClaudeApiMessage> {
        val filtered = entities.filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }
        // Anthropic API requires strictly alternating user/assistant messages starting with user.
        val merged = mutableListOf<ClaudeApiMessage>()
        for (msg in filtered) {
            val apiRole = if (msg.role == MessageRole.USER) "user" else "assistant"
            if (merged.isEmpty() && apiRole != "user") continue
            val last = merged.lastOrNull()
            if (last != null && last.role == apiRole) {
                merged[merged.lastIndex] = last.copy(content = "${last.content}\n\n${msg.content}")
            } else {
                merged.add(ClaudeApiMessage(role = apiRole, content = msg.content))
            }
        }
        return merged
    }

    suspend fun clearRotationLog() {
        rotationEventDao.clearAll()
    }
}
