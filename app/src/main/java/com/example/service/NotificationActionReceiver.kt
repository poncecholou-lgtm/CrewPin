package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.RelayKeyApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val app = context.applicationContext as? RelayKeyApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_ROTATE_NEXT -> {
                        app.repository.rotateToNextBackup(
                            reason = "Switched via notification dashboard",
                            isAutomatic = false
                        )
                    }
                    ACTION_PAUSE_MONITOR -> {
                        app.repository.updateSettings {
                            it.copy(notificationDashboardEnabled = false)
                        }
                        KeyMonitorService.stop(context)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_ROTATE_NEXT = "com.example.action.NOTIF_ROTATE_NEXT"
        const val ACTION_PAUSE_MONITOR = "com.example.action.NOTIF_PAUSE_MONITOR"
    }
}
