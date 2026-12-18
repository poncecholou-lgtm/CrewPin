package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.crypto.KeyProtector
import com.example.data.local.AccountStatus
import com.example.data.local.ApiProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MessageRole
import com.example.data.prefs.MonitorPreferencesRepository
import com.example.data.remote.ClaudeCallResult
import com.example.data.remote.ClaudeGateway
import com.example.data.remote.ClaudeMessageRequest
import com.example.data.remote.RateLimitTelemetry
import com.example.data.repository.NotificationBridge
import com.example.data.repository.RelayKeyRepository
import com.example.data.repository.SendMessageOutcome
import com.example.service.RelayNotificationManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KeyRotationEngineTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var fakeGateway: FakeClaudeGateway
    private lateinit var bridge: RecordingNotificationBridge
    private lateinit var repository: RelayKeyRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        fakeGateway = FakeClaudeGateway()
        bridge = RecordingNotificationBridge()
        repository = RelayKeyRepository(
            accountDao = db.apiAccountDao(),
            conversationDao = db.conversationDao(),
            rotationEventDao = db.rotationEventDao(),
            prefsRepo = MonitorPreferencesRepository(context),
            keyProtector = InMemoryKeyProtector(),
            claudeGateway = fakeGateway,
            notificationBridge = bridge
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `seamless failover rotates to backup and replays full conversation on 429`() = runTest {
        val primaryId = repository.addAccount("Primary Personal", "sk-ant-primary-1234", "claude-sonnet-4-20250514", 10_000L)
        val backupId = repository.addAccount("Backup Work", "sk-ant-backup-5678", "claude-sonnet-4-20250514", 50_000L)

        val convId = repository.createConversation("Kotlin Architecture")

        // Turn 1 succeeds on Primary
        fakeGateway.responses["sk-ant-primary-1234"] = ArrayDeque(
            listOf(
                ClaudeCallResult.Success(
                    text = "Here is a clean MVVM pattern.",
                    inputTokens = 100,
                    outputTokens = 150,
                    modelUsed = "claude-sonnet-4-20250514",
                    telemetry = RateLimitTelemetry(tokensRemaining = 4_000L)
                ),
                // Turn 2 hits HTTP 429 free token exhaustion on Primary!
                ClaudeCallResult.Exhausted(
                    httpCode = 429,
                    reason = "HTTP 429: Free token limit reached",
                    telemetry = RateLimitTelemetry(tokensRemaining = 0L, retryAfterSeconds = 3600L)
                )
            )
        )

        fakeGateway.responses["sk-ant-backup-5678"] = ArrayDeque(
            listOf(
                ClaudeCallResult.Success(
                    text = "Continuing seamlessly from Backup Work!",
                    inputTokens = 280,
                    outputTokens = 120,
                    modelUsed = "claude-sonnet-4-20250514",
                    telemetry = RateLimitTelemetry(tokensRemaining = 49_600L)
                )
            )
        )

        val turn1 = repository.sendMessageWithSeamlessFailover(convId, "Explain MVVM in Android")
        assertTrue(turn1 is SendMessageOutcome.Success)
        assertEquals("Primary Personal", (turn1 as SendMessageOutcome.Success).usedAccountLabel)

        // Turn 2: Primary returns 429, engine must rotate to Backup Work and replay all 3 messages (user, assistant, user)
        val turn2 = repository.sendMessageWithSeamlessFailover(convId, "Now add Room persistence")
        assertTrue(turn2 is SendMessageOutcome.Success)
        val success2 = turn2 as SendMessageOutcome.Success
        assertEquals("Backup Work", success2.usedAccountLabel)
        assertEquals("Primary Personal", success2.rotatedFromLabel)

        // Verify Backup received full conversation history
        val backupRequest = fakeGateway.capturedRequests.last { it.first == "sk-ant-backup-5678" }.second
        assertEquals(3, backupRequest.messages.size)
        assertEquals("user", backupRequest.messages[0].role)
        assertEquals("Explain MVVM in Android", backupRequest.messages[0].content)
        assertEquals("assistant", backupRequest.messages[1].role)
        assertEquals("user", backupRequest.messages[2].role)
        assertEquals("Now add Room persistence", backupRequest.messages[2].content)

        // Verify account states
        val accounts = repository.accounts.first()
        val primary = accounts.first { it.id == primaryId }
        val backup = accounts.first { it.id == backupId }
        assertEquals(AccountStatus.EXHAUSTED, primary.status)
        assertEquals(AccountStatus.ACTIVE, backup.status)

        // Verify inline switch event and rotation audit log
        val messages = repository.observeMessages(convId).first()
        assertTrue(messages.any { it.role == MessageRole.SWITCH_EVENT })
        assertEquals(1, repository.rotationEvents.first().size)
        assertEquals(1, bridge.rotationNotifications.size)
        assertEquals("Backup Work", bridge.rotationNotifications.first().second)
    }

    @Test
    fun `returns AllExhausted and notifies when no healthy backup remains`() = runTest {
        repository.addAccount("Only Key", "sk-ant-only-9999", "claude-sonnet-4-20250514", 10_000L)
        val convId = repository.createConversation("Solo")

        fakeGateway.responses["sk-ant-only-9999"] = ArrayDeque(
            listOf(
                ClaudeCallResult.Exhausted(
                    httpCode = 429,
                    reason = "HTTP 429: Credit balance too low",
                    telemetry = RateLimitTelemetry()
                )
            )
        )

        val outcome = repository.sendMessageWithSeamlessFailover(convId, "Hello Claude")
        assertTrue(outcome is SendMessageOutcome.AllExhausted)
        assertEquals(1, bridge.allExhaustedCalls.size)
    }

    @Test
    fun `dashboard notification builds cleanly with active account`() {
        val manager = RelayNotificationManager(context)
        val notification = manager.buildDashboardNotification()
        assertNotNull(notification)
        manager.sendSimulatedRotationAlert(com.example.data.prefs.MonitorSettings())
    }

    @Test
    fun `simulation runner completes 429 failover without modifying real Room accounts`() = runTest {
        val viewModel = com.example.ui.RelayKeyViewModel(repository, RelayNotificationManager(context))
        viewModel.runFailoverSimulation("Test prompt for simulator")
        org.robolectric.shadows.ShadowLooper.idleMainLooper(5, java.util.concurrent.TimeUnit.SECONDS)
        val sim = viewModel.simulationState.value
        assertEquals(com.example.ui.SimulationStage.COMPLETED, sim.stage)
        assertEquals(AccountStatus.EXHAUSTED, sim.primaryStatus)
        assertEquals(AccountStatus.ACTIVE, sim.backupStatus)
        assertTrue(sim.messages.any { it.role == "switch" })
        assertEquals(0, repository.accounts.first().size)
    }

    @Test
    fun `cross-provider failover switches from OpenRouter to Gemini using Gemini model`() = runTest {
        val openRouterId = repository.addAccount(
            label = "OpenRouter Free",
            rawApiKey = "sk-or-v1-free-1111",
            preferredModel = "openrouter/free",
            tokenBudget = 50_000L,
            provider = ApiProvider.OPENROUTER
        )
        val geminiId = repository.addAccount(
            label = "Gemini Free Backup",
            rawApiKey = "AIzaSyFreeBackup2222",
            preferredModel = "gemini-3.8-flash",
            tokenBudget = 50_000L,
            provider = ApiProvider.GEMINI
        )

        val convId = repository.createConversation("Free Multi-Provider")

        fakeGateway.responses["sk-or-v1-free-1111"] = ArrayDeque(
            listOf(
                ClaudeCallResult.Success(
                    text = "Reply from OpenRouter.",
                    inputTokens = 40,
                    outputTokens = 60,
                    modelUsed = "openrouter/free",
                    telemetry = RateLimitTelemetry()
                ),
                ClaudeCallResult.Exhausted(
                    httpCode = 429,
                    reason = "Limit reached (429): Daily free quota exceeded",
                    telemetry = RateLimitTelemetry(retryAfterSeconds = 3600L)
                )
            )
        )

        fakeGateway.responses["AIzaSyFreeBackup2222"] = ArrayDeque(
            listOf(
                ClaudeCallResult.Success(
                    text = "Continuing on Gemini Free!",
                    inputTokens = 100,
                    outputTokens = 50,
                    modelUsed = "gemini-3.8-flash",
                    telemetry = RateLimitTelemetry()
                )
            )
        )

        val firstTurn = repository.sendMessageWithSeamlessFailover(convId, "Give me a quick meal idea")
        assertTrue(firstTurn is SendMessageOutcome.Success)
        assertEquals("OpenRouter Free", (firstTurn as SendMessageOutcome.Success).usedAccountLabel)

        val secondTurn = repository.sendMessageWithSeamlessFailover(convId, "Make it vegetarian")
        assertTrue(secondTurn is SendMessageOutcome.Success)
        val success2 = secondTurn as SendMessageOutcome.Success
        assertEquals("Gemini Free Backup", success2.usedAccountLabel)
        assertEquals("OpenRouter Free", success2.rotatedFromLabel)

        val geminiCall = fakeGateway.capturedProviderCalls.last { it.second == "AIzaSyFreeBackup2222" }
        assertEquals(ApiProvider.GEMINI, geminiCall.first)
        assertEquals("gemini-3.8-flash", geminiCall.third.model)
        assertEquals(3, geminiCall.third.messages.size)

        val accounts = repository.accounts.first()
        assertEquals(AccountStatus.EXHAUSTED, accounts.first { it.id == openRouterId }.status)
        assertEquals(AccountStatus.ACTIVE, accounts.first { it.id == geminiId }.status)
    }

    private class InMemoryKeyProtector : KeyProtector {
        override fun encrypt(plainText: String): String = "enc:$plainText"
        override fun decrypt(cipherText: String): String = cipherText.removePrefix("enc:")
        override fun maskKey(rawKey: String): String = "sk-ant-••••${rawKey.takeLast(4)}"
    }

    private class FakeClaudeGateway : ClaudeGateway {
        val responses = mutableMapOf<String, ArrayDeque<ClaudeCallResult>>()
        val capturedRequests = mutableListOf<Pair<String, ClaudeMessageRequest>>()
        val capturedProviderCalls = mutableListOf<Triple<ApiProvider, String, ClaudeMessageRequest>>()

        override suspend fun sendMessage(
            apiKey: String,
            request: ClaudeMessageRequest
        ): ClaudeCallResult {
            capturedRequests.add(apiKey to request)
            val queue = responses[apiKey] ?: return ClaudeCallResult.Failure("No stubbed response")
            return if (queue.isEmpty()) ClaudeCallResult.Failure("Queue exhausted") else queue.removeFirst()
        }

        override suspend fun sendMessageForProvider(
            provider: ApiProvider,
            apiKey: String,
            request: ClaudeMessageRequest
        ): ClaudeCallResult {
            capturedProviderCalls.add(Triple(provider, apiKey, request))
            return sendMessage(apiKey, request)
        }
    }

    private class RecordingNotificationBridge : NotificationBridge {
        var refreshCount = 0
        val rotationNotifications = mutableListOf<Triple<String, String, String>>()
        val allExhaustedCalls = mutableListOf<Pair<String, String>>()

        override fun refreshDashboard() {
            refreshCount++
        }

        override fun notifyRotation(
            fromLabel: String,
            toLabel: String,
            reason: String,
            isAutomatic: Boolean
        ) {
            rotationNotifications.add(Triple(fromLabel, toLabel, reason))
        }

        override fun notifyLowQuota(
            accountLabel: String,
            percentRemaining: Int,
            tokensRemaining: Long
        ) = Unit

        override fun notifyAllExhausted(lastAccountLabel: String, reason: String) {
            allExhaustedCalls.add(lastAccountLabel to reason)
        }
    }
}
