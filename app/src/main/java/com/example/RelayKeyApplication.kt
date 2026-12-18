package com.example

import android.app.Application
import com.example.data.crypto.AndroidKeystoreKeyProtector
import com.example.data.local.AppDatabase
import com.example.data.prefs.MonitorPreferencesRepository
import com.example.data.remote.AnthropicClaudeGateway
import com.example.data.repository.RelayKeyRepository
import com.example.service.KeyMonitorService
import com.example.service.RelayNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class RelayKeyApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: AppDatabase
        private set

    lateinit var notificationManager: RelayNotificationManager
        private set

    lateinit var repository: RelayKeyRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        notificationManager = RelayNotificationManager(this).apply {
            ensureChannels()
        }
        val prefsRepo = MonitorPreferencesRepository(this)
        val keyProtector = AndroidKeystoreKeyProtector()
        val claudeGateway = AnthropicClaudeGateway()

        repository = RelayKeyRepository(
            accountDao = database.apiAccountDao(),
            conversationDao = database.conversationDao(),
            rotationEventDao = database.rotationEventDao(),
            prefsRepo = prefsRepo,
            keyProtector = keyProtector,
            claudeGateway = claudeGateway,
            notificationBridge = notificationManager
        )

        appScope.launch {
            combine(
                repository.accounts,
                repository.rotationEvents,
                repository.settings
            ) { accounts, events, settings ->
                Triple(accounts, events, settings)
            }.collect { (accounts, events, settings) ->
                notificationManager.updateSnapshot(accounts, events, settings)
                if (settings.notificationDashboardEnabled && notificationManager.hasNotificationPermission()) {
                    runCatching { KeyMonitorService.start(this@RelayKeyApplication) }
                }
            }
        }
    }
}
