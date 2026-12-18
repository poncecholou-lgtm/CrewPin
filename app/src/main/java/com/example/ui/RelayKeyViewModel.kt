package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountStatus
import com.example.data.local.ApiAccountEntity
import com.example.data.local.ApiProvider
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
    IDLE("Ready", "Account 1 is almost out of credits (12% left). Account 2 is full and ready to take over."),
    SENDING_PRIMARY("Sending message…", "Sending your message using Account 1."),
    HIT_429("Out of credits", "Account 1 ran out of free credits, so RelayKey catches it automatically."),
    PROMOTING_BACKUP("Switching accounts", "Account 2 takes over automatically—you don't need to tap anything."),
    REPLAYING_CONTEXT("Continuing chat", "Sending your chat history to Account 2 so it remembers everything…"),
    COMPLETED("Done", "Your chat kept going on Account 2 without losing a single message.")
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
            content = "Can you plan a simple 2-day weekend trip?"
        ),
        SimulationMessage(
            id = 2,
            role = "assistant",
            content = "Sure! Day 1: morning coffee walk, city museum, and dinner downtown.",
            accountBadge = "Account 1"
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
        model: String = "",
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
        tokenBudget: Long,
        provider: ApiProvider = ApiProvider.OPENROUTER
    ) {
        viewModelScope.launch {
            repository.addAccount(label, rawApiKey, preferredModel, tokenBudget, provider)
            snackbarFlow.value = "Added ${provider.displayName} key \"$label\""
        }
    }

    fun updateAccount(
        accountId: Long,
        label: String,
        newRawApiKey: String?,
        preferredModel: String,
        tokenBudget: Long,
        provider: ApiProvider? = null
    ) {
        viewModelScope.launch {
            repository.updateAccountDetails(accountId, label, newRawApiKey, preferredModel, tokenBudget, provider)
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
            snackbarFlow.value = "Active key updated"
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

    fun runFailoverSimulation(customPrompt: String = "Add a few good budget food spots for Day 1.") {
        if (simulationStateFlow.value.isRunning) return
        val prompt = customPrompt.trim().ifBlank {
            "Add a few good budget food spots for Day 1."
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
                        content = "Out of free credits",
                        accountBadge = "Switched to Account 2"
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
                        content = "Here are 3 affordable lunch & dinner picks near downtown—and we picked up right where your trip plan left off!",
                        accountBadge = "Account 2"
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
