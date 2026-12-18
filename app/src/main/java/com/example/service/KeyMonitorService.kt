package com.example.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.RelayKeyApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class KeyMonitorService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as RelayKeyApplication
        val notificationManager = app.notificationManager
        val repository = app.repository

        val initialNotification = notificationManager.buildDashboardNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                RelayNotificationManager.DASHBOARD_NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(
                RelayNotificationManager.DASHBOARD_NOTIFICATION_ID,
                initialNotification
            )
        }

        serviceScope.launch {
            combine(
                repository.accounts,
                repository.rotationEvents,
                repository.settings
            ) { accounts, events, settings ->
                Triple(accounts, events, settings)
            }.collect { (accounts, events, settings) ->
                notificationManager.updateSnapshot(accounts, events, settings)
                if (!settings.notificationDashboardEnabled) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                } else {
                    notificationManager.refreshDashboard()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_REFRESH, ACTION_START, null -> {
                val app = application as RelayKeyApplication
                app.notificationManager.refreshDashboard()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.action.START_MONITOR"
        const val ACTION_STOP = "com.example.action.STOP_MONITOR"
        const val ACTION_REFRESH = "com.example.action.REFRESH_MONITOR"

        fun start(context: Context) {
            val intent = Intent(context, KeyMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, KeyMonitorService::class.java))
        }
    }
}
