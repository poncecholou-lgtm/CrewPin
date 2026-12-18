package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AccountStatus
import com.example.data.local.ApiAccountEntity
import com.example.data.local.RotationEventEntity
import com.example.data.prefs.AlertUrgency
import com.example.data.prefs.MonitorSettings
import com.example.data.prefs.VibrationStyle
import com.example.data.repository.NotificationBridge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RelayNotificationManager(
    private val context: Context
) : NotificationBridge {

    private val systemManager: NotificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    @Volatile
    private var latestAccounts: List<ApiAccountEntity> = emptyList()

    @Volatile
    private var latestEvents: List<RotationEventEntity> = emptyList()

    @Volatile
    private var latestSettings: MonitorSettings = MonitorSettings()

    fun updateSnapshot(
        accounts: List<ApiAccountEntity>,
        events: List<RotationEventEntity>,
        settings: MonitorSettings
    ) {
        latestAccounts = accounts
        latestEvents = events
        latestSettings = settings
    }

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val dashboardChannel = NotificationChannel(
            CHANNEL_DASHBOARD,
            context.getString(R.string.channel_dashboard_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_dashboard_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val silentAlertChannel = NotificationChannel(
            CHANNEL_ALERT_SILENT,
            context.getString(R.string.channel_alert_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_alert_desc)
            enableVibration(false)
            setSound(null, null)
        }

        val standardAlertChannel = NotificationChannel(
            CHANNEL_ALERT_STANDARD,
            context.getString(R.string.channel_alert_standard_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_alert_desc)
            enableVibration(true)
        }

        val urgentAlertChannel = NotificationChannel(
            CHANNEL_ALERT_URGENT,
            context.getString(R.string.channel_alert_urgent_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alert_desc)
            enableVibration(true)
            enableLights(true)
        }

        systemManager.createNotificationChannels(
            listOf(dashboardChannel, silentAlertChannel, standardAlertChannel, urgentAlertChannel)
        )
    }

    fun buildDashboardNotification(
        accounts: List<ApiAccountEntity> = latestAccounts,
        events: List<RotationEventEntity> = latestEvents,
        settings: MonitorSettings = latestSettings
    ): Notification {
        ensureChannels()

        val active = accounts.firstOrNull {
            it.status == AccountStatus.ACTIVE || it.status == AccountStatus.LOW_QUOTA
        }
        val readyBackups = accounts.count {
            it.id != active?.id && (it.status == AccountStatus.STANDBY || it.status == AccountStatus.LOW_QUOTA)
        }
        val exhaustedCount = accounts.count { it.status == AccountStatus.EXHAUSTED }

        val activeTitle = if (active != null) {
            "Active: ${active.label}"
        } else if (accounts.isEmpty()) {
            "RelayKey: No API Keys Added"
        } else {
            "All Keys Exhausted ($exhaustedCount)"
        }

        val progressPct = active?.let { (it.remainingRatio * 100f).toInt().coerceIn(0, 100) } ?: 0
        val tokensLine = when {
            active == null && accounts.isEmpty() -> "Tap Open Chat or add a Claude API key"
            active == null -> "Waiting for cooldown reset or manual key"
            settings.showTokensInNotification -> "${formatCompactTokens(active.tokensRemainingEstimate)} / ${formatCompactTokens(active.tokenBudget)} tokens ($progressPct%)"
            else -> "Quota status: ${active.status.name.replace('_', ' ')}"
        }

        val statusBadge = when (active?.status) {
            AccountStatus.ACTIVE -> "HEALTHY"
            AccountStatus.LOW_QUOTA -> "LOW QUOTA"
            AccountStatus.EXHAUSTED -> "EXHAUSTED"
            else -> if (accounts.isEmpty()) "SETUP" else "STOPPED"
        }

        val statusColor = when (active?.status) {
            AccountStatus.ACTIVE -> 0xFF22C55E.toInt()
            AccountStatus.LOW_QUOTA -> 0xFFF59E0B.toInt()
            AccountStatus.EXHAUSTED -> 0xFFEF4444.toInt()
            else -> 0xFFD97757.toInt()
        }

        val backupLabel = "$readyBackups backup${if (readyBackups == 1) "" else "s"} ready"
        val autoModeText = if (settings.autoRotateEnabled) "Auto-Rotate ON" else "Auto-Rotate PAUSED"
        val keyLine = if (active != null) {
            "${active.maskedKey} • $autoModeText"
        } else {
            autoModeText
        }

        val lastEvent = events.firstOrNull()
        val lastEventLine = if (lastEvent != null) {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(lastEvent.timestampMs))
            "Last switch ($timeStr): ${lastEvent.fromAccountLabel} → ${lastEvent.toAccountLabel}"
        } else {
            "Monitoring live • 0 switches recorded"
        }

        val compactView = RemoteViews(context.packageName, R.layout.notification_status_compact).apply {
            setTextViewText(R.id.notif_active_label, activeTitle)
            setTextViewText(R.id.notif_backup_badge, backupLabel)
            setTextViewText(R.id.notif_quota_summary, tokensLine)
            setProgressBar(R.id.notif_token_progress, 100, progressPct, false)
        }

        val expandedView = RemoteViews(context.packageName, R.layout.notification_status_expanded).apply {
            setTextViewText(R.id.notif_exp_title, activeTitle)
            setTextViewText(R.id.notif_exp_status, statusBadge)
            setTextColor(R.id.notif_exp_status, statusColor)
            setTextViewText(R.id.notif_exp_key_line, keyLine)
            setProgressBar(R.id.notif_exp_progress, 100, progressPct, false)
            setTextViewText(R.id.notif_exp_tokens, tokensLine)
            setTextViewText(R.id.notif_exp_backups, backupLabel)
            setTextViewText(R.id.notif_exp_last_event, lastEventLine)
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_START_TAB, "dashboard")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openChatIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_CHAT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_START_TAB, "chat")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rotateNextIntent = PendingIntent.getBroadcast(
            context,
            REQ_ROTATE_NEXT,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_ROTATE_NEXT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pauseMonitorIntent = PendingIntent.getBroadcast(
            context,
            REQ_PAUSE_MONITOR,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = NotificationActionReceiver.ACTION_PAUSE_MONITOR
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_DASHBOARD)
            .setSmallIcon(R.drawable.ic_stat_relay)
            .setContentTitle(activeTitle)
            .setContentText("$tokensLine • $backupLabel")
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(compactView)
            .setCustomBigContentView(expandedView)
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, context.getString(R.string.action_rotate_now), rotateNextIntent)
            .addAction(0, context.getString(R.string.action_open_chat), openChatIntent)
            .addAction(0, context.getString(R.string.action_pause_monitor), pauseMonitorIntent)
            .build()
    }

    override fun refreshDashboard() {
        if (!latestSettings.notificationDashboardEnabled) return
        if (!hasNotificationPermission()) return
        val notification = buildDashboardNotification()
        runCatching {
            NotificationManagerCompat.from(context).notify(DASHBOARD_NOTIFICATION_ID, notification)
        }
    }

    override fun notifyRotation(
        fromLabel: String,
        toLabel: String,
        reason: String,
        isAutomatic: Boolean
    ) {
        val settings = latestSettings
        if (isAutomatic && !settings.notifyOnAutoRotate) return
        if (!hasNotificationPermission()) return
        ensureChannels()

        val title = formatTemplate(settings.customAlertTitle, fromLabel, toLabel, reason)
            .ifBlank { "Claude Key Rotated" }
        val body = formatTemplate(settings.customAlertTemplate, fromLabel, toLabel, reason)
            .ifBlank { "Switched $fromLabel → $toLabel ($reason)" }

        postCustomAlert(
            notificationId = ALERT_ROTATION_NOTIFICATION_ID,
            title = title,
            body = body,
            settings = settings
        )
    }

    override fun notifyLowQuota(
        accountLabel: String,
        percentRemaining: Int,
        tokensRemaining: Long
    ) {
        val settings = latestSettings
        if (!settings.notifyOnLowQuota) return
        if (!hasNotificationPermission()) return
        ensureChannels()

        postCustomAlert(
            notificationId = ALERT_LOW_QUOTA_NOTIFICATION_ID,
            title = "Low Claude Token Quota ($percentRemaining%)",
            body = "$accountLabel has ~${formatCompactTokens(tokensRemaining)} tokens left. Backup key is standing by.",
            settings = settings
        )
    }

    override fun notifyAllExhausted(lastAccountLabel: String, reason: String) {
        val settings = latestSettings
        if (!settings.notifyOnAllExhausted) return
        if (!hasNotificationPermission()) return
        ensureChannels()

        postCustomAlert(
            notificationId = ALERT_EXHAUSTED_NOTIFICATION_ID,
            title = "All Claude Keys Exhausted",
            body = "$lastAccountLabel hit limit ($reason). Add a new backup key or reset cooldown.",
            settings = settings.copy(alertUrgency = AlertUrgency.URGENT)
        )
    }

    fun sendTestAlert(settings: MonitorSettings) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val title = formatTemplate(
            settings.customAlertTitle,
            "Primary Key",
            "Backup Key",
            "Test Alert"
        ).ifBlank { "Claude Key Rotated" }
        val body = formatTemplate(
            settings.customAlertTemplate,
            "Primary Key",
            "Backup Key",
            "429 Free Tokens Exhausted"
        ).ifBlank { "Switched Primary Key -> Backup Key (429 Free Tokens Exhausted)" }

        postCustomAlert(
            notificationId = ALERT_TEST_NOTIFICATION_ID,
            title = title,
            body = body,
            settings = settings
        )
    }

    fun sendSimulatedRotationAlert(settings: MonitorSettings) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val baseTitle = formatTemplate(
            settings.customAlertTitle,
            "Sandbox Primary",
            "Sandbox Backup #1",
            "HTTP 429 Token Limit"
        ).ifBlank { "Claude Key Rotated" }
        val body = formatTemplate(
            settings.customAlertTemplate,
            "Sandbox Primary",
            "Sandbox Backup #1",
            "HTTP 429: Free Tokens Exhausted"
        ).ifBlank { "Switched Sandbox Primary -> Sandbox Backup #1 (HTTP 429: Free Tokens Exhausted)" }

        postCustomAlert(
            notificationId = ALERT_TEST_NOTIFICATION_ID,
            title = "[Simulation] $baseTitle",
            body = body,
            settings = settings
        )
    }

    private fun postCustomAlert(
        notificationId: Int,
        title: String,
        body: String,
        settings: MonitorSettings
    ) {
        val channelId = when (settings.alertUrgency) {
            AlertUrgency.SILENT -> CHANNEL_ALERT_SILENT
            AlertUrgency.STANDARD -> CHANNEL_ALERT_STANDARD
            AlertUrgency.URGENT -> CHANNEL_ALERT_URGENT
        }
        val priority = when (settings.alertUrgency) {
            AlertUrgency.SILENT -> NotificationCompat.PRIORITY_LOW
            AlertUrgency.STANDARD -> NotificationCompat.PRIORITY_DEFAULT
            AlertUrgency.URGENT -> NotificationCompat.PRIORITY_HIGH
        }

        val openChatIntent = PendingIntent.getActivity(
            context,
            REQ_OPEN_CHAT_ALERT,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_START_TAB, "chat")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_relay)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openChatIntent)
            .setAutoCancel(true)
            .setPriority(priority)
            .addAction(0, context.getString(R.string.action_open_chat), openChatIntent)

        if (settings.alertUrgency == AlertUrgency.SILENT) {
            builder.setSilent(true)
        } else if (settings.vibrationStyle != VibrationStyle.OFF) {
            builder.setVibrate(settings.vibrationStyle.pattern)
            triggerVibration(settings.vibrationStyle)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }

    private fun triggerVibration(style: VibrationStyle) {
        if (style == VibrationStyle.OFF || style.pattern.isEmpty()) return
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(style.pattern, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(style.pattern, -1)
                }
            }
        }
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun formatTemplate(
        template: String,
        from: String,
        to: String,
        reason: String
    ): String {
        return template
            .replace("{from}", from)
            .replace("{to}", to)
            .replace("{reason}", reason)
    }

    private fun formatCompactTokens(tokens: Long): String {
        return when {
            tokens >= 1_000_000L -> String.format(Locale.US, "%.1fM", tokens / 1_000_000f)
            tokens >= 1_000L -> String.format(Locale.US, "%.1fk", tokens / 1_000f)
            else -> tokens.toString()
        }
    }

    companion object {
        const val CHANNEL_DASHBOARD = "relaykey_dashboard_live"
        const val CHANNEL_ALERT_SILENT = "relaykey_alert_silent"
        const val CHANNEL_ALERT_STANDARD = "relaykey_alert_standard"
        const val CHANNEL_ALERT_URGENT = "relaykey_alert_urgent"

        const val DASHBOARD_NOTIFICATION_ID = 1001
        const val ALERT_ROTATION_NOTIFICATION_ID = 2001
        const val ALERT_LOW_QUOTA_NOTIFICATION_ID = 2002
        const val ALERT_EXHAUSTED_NOTIFICATION_ID = 2003
        const val ALERT_TEST_NOTIFICATION_ID = 2099

        const val EXTRA_START_TAB = "extra_start_tab"

        private const val REQ_OPEN_APP = 101
        private const val REQ_OPEN_CHAT = 102
        private const val REQ_ROTATE_NEXT = 103
        private const val REQ_PAUSE_MONITOR = 104
        private const val REQ_OPEN_CHAT_ALERT = 105
    }
}
