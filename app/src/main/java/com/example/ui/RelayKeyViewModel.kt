package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountStatus
import com.example.data.local.ApiAccountEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.RotationEventEntity
import com.example.data.prefs.MonitorSettings
import com.example.data.repository.RelayKeyRepository
import com.example.data.repository.SendMessageOutcome
import com.example.data.repository.VerifyKeyOutcome
import com.example.service.RelayNotificationManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SimulationStage(val label: String, val detail: String) {
    IDLE("Ready", "Sandbox Primary is active at 12% free tokens; Sandbox Backup #1 is standing by at 100%."),
    SENDING_PRIMARY("Sending to Primary", "Dispatching full conversation payload with Sandbox Primary (sk-ant-demo•••10a1)…"),
    HIT_429("HTTP 429 Exhausted", "Anthropic returned 429 rate_limit_error (free tokens depleted). Marking Primary exhausted with cooldown."),
    PROMOTING_BACKUP("Promoting Backup", "Auto-rotating priority queue: Sandbox Backup #1 (sk-ant-demo•••88b4) promoted to ACTIVE."),
    REPLAYING_CONTEXT("Replaying Context", "Re-sending all prior messages + latest prompt to Sandbox Backup #1 without dropping the thread…"),
    COMPLETED("Seamless Reply Delivered", "Conversation continued uninterrupted on Sandbox Backup #1 with zero lost messages.")
}

data class SimulationMessage(
    val id: Int,
    val role: String, // "user", "assistant", "switch"
    val content: String,
    val accountBadge: String? = null
)

data class SimulationUiState(
    val primaryQuotaPercent: Int = 12,
    val primaryStatus: AccountStatus = AccountStatus.LOW_QUOTA,
    val backupQuotaPercent: Int = 100,
    val backupStatus: AccountStatus = AccountStatus.STANDBY,
    val stage: SimulationStage = SimulationStage.IDLE,
    val fireRealAlert: Boolean = true,
    val isRunning: Boolean = false,
    val messages: List<SimulationMessage> = listOf(
        SimulationMessage(
            id = 1,
            role = "user",
            content = "Help me refactor this Kotlin Repository to use Flow."
        ),
        SimulationMessage(
            id = 2,
            role = "assistant",
            content = "Sure! Expose a cold Flow from your DAO and map it with stateIn inside the ViewModel.",
            accountBadge = "Sandbox Primary • 318 tok"
        )
    )
)

data class RelayKeyUiState(
    val accounts: List<ApiAccountEntity> = emptyList(),
    val conversations: List<ConversationEntity> = emptyList(),
    val activeConversationId: Long? = null,
    val activeConversation: ConversationEntity? = null,
    val messages: List<ChatMessageEntity> = emptyList(),
    val rotationEvents: List<RotationEventEntity> = emptyList(),
    val settings: MonitorSettings = MonitorSettings(),
    val isSending: Boolean = false,
    val verifyingAccountId: Long? = null,
    val snackbarMessage: String? = null,
    val chatErrorBanner: String? = null
) {
    val activeAccount: ApiAccountEntity?
        get() = accounts.firstOrNull {
            it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA
        }

    val readyBackupCount: Int
        get() {
            val activeId = activeAccount?.id
            return accounts.count {
                it.id != activeId && (it.status == AccountStatus.STANDBY || it.status == AccountStatus.LOW_QUOTA)
            }
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RelayKeyViewModel(
    private val repository: RelayKeyRepository,
    private val notificationManager: RelayNotificationManager? = null
) : ViewModel() {

    private val selectedConversationId = MutableStateFlow<Long?>(null)
    private val isSendingFlow = MutableStateFlow(false)
    private val verifyingAccountIdFlow = MutableStateFlow<Long?>(null)
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val chatErrorFlow = MutableStateFlow<String?>(null)
    private val simulationStateFlow = MutableStateFlow(SimulationUiState())
    private var simulationJob: Job? = null

    val simulationState: StateFlow<SimulationUiState> = simulationStateFlow

    private val activeMessagesFlow = selectedConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
    }

    private val activeConversationFlow = selectedConversationId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeConversation(id)
    }

    private val transientFlow = combine(
        isSendingFlow,
        verifyingAccountIdFlow,
        snackbarFlow,
        chatErrorFlow
    ) { isSending, verifyingId, snackbar, chatError ->
        TransientUiState(isSending, verifyingId, snackbar, chatError)
    }

    private val coreDataFlow = combine(
        repository.accounts,
        repository.conversations,
        repository.rotationEvents,
        repository.settings
    ) { accounts, conversations, events, settings ->
        CoreDataState(accounts, conversations, events, settings)
    }

    val uiState: StateFlow<RelayKeyUiState> = combine(
        coreDataFlow,
        selectedConversationId,
        activeConversationFlow,
        activeMessagesFlow,
        transientFlow
    ) { core, selectedId, activeConv, messages, transient ->
        val resolvedId = selectedId ?: core.conversations.firstOrNull()?.id
        if (selectedId == null && resolvedId != null) {
            selectedConversationId.value = resolvedId
        }
        RelayKeyUiState(
            accounts = core.accounts,
            conversations = core.conversations,
            activeConversationId = resolvedId,
            activeConversation = activeConv,
            messages = messages,
            rotationEvents = core.events,
            settings = core.settings,
            isSending = transient.isSending,
            verifyingAccountId = transient.verifyingId,
            snackbarMessage = transient.snackbar,
            chatErrorBanner = transient.chatError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RelayKeyUiState()
    )

    fun selectConversation(conversationId: Long) {
        selectedConversationId.value = conversationId
        chatErrorFlow.value = null
    }

    fun createNewConversation(
        model: String = ApiAccountEntity.DEFAULT_CLAUDE_MODEL,
        systemPrompt: String = ""
    ) {
        viewModelScope.launch {
            val id = repository.createConversation(model = model, systemPrompt = systemPrompt)
            selectedConversationId.value = id
            chatErrorFlow.value = null
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            if (selectedConversationId.value == conversationId) {
                selectedConversationId.value = null
            }
        }
    }

    fun updateConversationModel(model: String) {
        val convId = uiState.value.activeConversationId ?: return
        viewModelScope.launch {
            repository.updateConversationModel(convId, model)
        }
    }

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || isSendingFlow.value) return

        viewModelScope.launch {
            isSendingFlow.value = true
            chatErrorFlow.value = null
            try {
                val convId = uiState.value.activeConversationId
                    ?: repository.createConversation().also { selectedConversationId.value = it }

                when (val outcome = repository.sendMessageWithSeamlessFailover(convId, trimmed)) {
                    is SendMessageOutcome.Success -> {
                        if (outcome.rotatedFromLabel != null) {
                            snackbarFlow.value =
                                "Seamlessly switched ${outcome.rotatedFromLabel} -> ${outcome.usedAccountLabel}"
                        }
                    }
                    is SendMessageOutcome.AllExhausted -> {
                        chatErrorFlow.value = outcome.message
                    }
                    is SendMessageOutcome.Error -> {
                        chatErrorFlow.value = outcome.message
                    }
                }
            } finally {
                isSendingFlow.value = false
            }
        }
    }

    fun retryLastMessage() {
        val convId = uiState.value.activeConversationId ?: return
        if (isSendingFlow.value) return
        viewModelScope.launch {
            isSendingFlow.value = true
            chatErrorFlow.value = null
            try {
                when (val outcome = repository.retryLastMessage(convId)) {
                    is SendMessageOutcome.Success -> {
                        if (outcome.rotatedFromLabel != null) {
                            snackbarFlow.value =
                                "Rotated ${outcome.rotatedFromLabel} -> ${outcome.usedAccountLabel}"
                        }
                    }
                    is SendMessageOutcome.AllExhausted -> chatErrorFlow.value = outcome.message
                    is SendMessageOutcome.Error -> chatErrorFlow.value = outcome.message
                }
            } finally {
                isSendingFlow.value = false
            }
        }
    }

    fun addAccount(
        label: String,
        rawApiKey: String,
        preferredModel: String,
        tokenBudget: Long
    ) {
        viewModelScope.launch {
            repository.addAccount(label, rawApiKey, preferredModel, tokenBudget)
            snackbarFlow.value = "Added Claude account \"$label\""
        }
    }

    fun updateAccount(
        accountId: Long,
        label: String,
        newRawApiKey: String?,
        preferredModel: String,
        tokenBudget: Long
    ) {
        viewModelScope.launch {
            repository.updateAccountDetails(accountId, label, newRawApiKey, preferredModel, tokenBudget)
            snackbarFlow.value = "Updated \"$label\""
        }
    }

    fun deleteAccount(accountId: Long) {
        viewModelScope.launch {
            repository.deleteAccount(accountId)
            snackbarFlow.value = "Account removed"
        }
    }

    fun setActiveAccount(accountId: Long) {
        viewModelScope.launch {
            repository.setActiveAccount(accountId)
            snackbarFlow.value = "Active Claude account updated"
        }
    }

    fun rotateNow() {
        viewModelScope.launch {
            val next = repository.rotateToNextBackup(
                reason = "Manual rotation from Monitor",
                isAutomatic = false,
                conversationId = uiState.value.activeConversationId
            )
            snackbarFlow.value = if (next != null) {
                "Switched to ${next.label}"
            } else {
                "No healthy backup account available"
            }
        }
    }

    fun togglePauseAccount(accountId: Long) {
        viewModelScope.launch {
            repository.togglePauseAccount(accountId)
        }
    }

    fun resetAccountQuota(accountId: Long) {
        viewModelScope.launch {
            repository.resetAccountQuota(accountId)
            snackbarFlow.value = "Account quota & cooldown reset"
        }
    }

    fun movePriority(accountId: Long, moveUp: Boolean) {
        viewModelScope.launch {
            repository.movePriority(accountId, moveUp)
        }
    }

    fun verifyAccount(accountId: Long) {
        if (verifyingAccountIdFlow.value != null) return
        viewModelScope.launch {
            verifyingAccountIdFlow.value = accountId
            try {
                when (val result = repository.verifyAccountKey(accountId)) {
                    is VerifyKeyOutcome.Valid -> {
                        val rem = result.remainingTokens?.let { " ($it tokens left)" } ?: ""
                        snackbarFlow.value = "${result.accountLabel} verified$rem"
                    }
                    is VerifyKeyOutcome.RotatedOrExhausted -> {
                        snackbarFlow.value = "Key exhausted: ${result.message}"
                    }
                    is VerifyKeyOutcome.Invalid -> {
                        snackbarFlow.value = "Verification failed: ${result.message}"
                    }
                }
            } finally {
                verifyingAccountIdFlow.value = null
            }
        }
    }

    fun updateSettings(transform: (MonitorSettings) -> MonitorSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun sendTestAlert() {
        val current = uiState.value.settings
        notificationManager?.sendTestAlert(current)
        snackbarFlow.value = "Test rotation alert dispatched to notification bar"
    }

    fun clearRotationLog() {
        viewModelScope.launch {
            repository.clearRotationLog()
            snackbarFlow.value = "Rotation history cleared"
        }
    }

    fun consumeSnackbar() {
        snackbarFlow.value = null
    }

    fun dismissChatError() {
        chatErrorFlow.value = null
    }

    fun setSimulationFireRealAlert(enabled: Boolean) {
        simulationStateFlow.update { it.copy(fireRealAlert = enabled) }
    }

    fun resetSimulation() {
        simulationJob?.cancel()
        simulationJob = null
        simulationStateFlow.value = SimulationUiState(
            fireRealAlert = simulationStateFlow.value.fireRealAlert
        )
    }

    fun runFailoverSimulation(customPrompt: String = "Now add Room caching without interrupting this chat.") {
        if (simulationStateFlow.value.isRunning) return
        val prompt = customPrompt.trim().ifBlank {
            "Now add Room caching without interrupting this chat."
        }

        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            val baseMessages = SimulationUiState().messages + SimulationMessage(
                id = 3,
                role = "user",
                content = prompt
            )

            simulationStateFlow.update {
                it.copy(
                    primaryQuotaPercent = 12,
                    primaryStatus = AccountStatus.LOW_QUOTA,
                    backupQuotaPercent = 100,
                    backupStatus = AccountStatus.STANDBY,
                    stage = SimulationStage.SENDING_PRIMARY,
                    isRunning = true,
                    messages = baseMessages
                )
            }
            delay(750L)

            simulationStateFlow.update {
                it.copy(
                    primaryQuotaPercent = 0,
                    primaryStatus = AccountStatus.EXHAUSTED,
                    stage = SimulationStage.HIT_429
                )
            }
            delay(850L)

            simulationStateFlow.update {
                it.copy(
                    backupStatus = AccountStatus.ACTIVE,
                    stage = SimulationStage.PROMOTING_BACKUP,
                    messages = it.messages + SimulationMessage(
                        id = 4,
                        role = "switch",
                        content = "HTTP 429: Free tokens depleted",
                        accountBadge = "Sandbox Primary → Sandbox Backup #1"
                    )
                )
            }
            if (simulationStateFlow.value.fireRealAlert) {
                notificationManager?.sendSimulatedRotationAlert(uiState.value.settings)
            }
            delay(850L)

            simulationStateFlow.update {
                it.copy(stage = SimulationStage.REPLAYING_CONTEXT)
            }
            delay(900L)

            simulationStateFlow.update {
                it.copy(
                    backupQuotaPercent = 94,
                    stage = SimulationStage.COMPLETED,
                    isRunning = false,
                    messages = it.messages + SimulationMessage(
                        id = 5,
                        role = "assistant",
                        content = "Seamless switch complete! Continuing right where we left off: wrap your DAO Flow in a Repository and add @Entity caching with zero lost context.",
                        accountBadge = "Sandbox Backup #1 • 412 tok"
                    )
                )
            }
        }
    }

    private data class CoreDataState(
        val accounts: List<ApiAccountEntity>,
        val conversations: List<ConversationEntity>,
        val events: List<RotationEventEntity>,
        val settings: MonitorSettings
    )

    private data class TransientUiState(
        val isSending: Boolean,
        val verifyingId: Long?,
        val snackbar: String?,
        val chatError: String?
    )

    class Factory(
        private val repository: RelayKeyRepository,
        private val notificationManager: RelayNotificationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RelayKeyViewModel(repository, notificationManager) as T
        }
    }
}
