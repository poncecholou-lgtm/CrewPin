package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.relayKeyDataStore: DataStore<Preferences> by preferencesDataStore(name = "relaykey_prefs")

enum class AlertUrgency(val label: String, val subtitle: String) {
    SILENT("Silent Banner", "Appears quietly in notification shade without sound"),
    STANDARD("Standard Alert", "Default chime and shade notification"),
    URGENT("Urgent Heads-Up", "Pops over active screen with immediate banner")
}

enum class VibrationStyle(val label: String, val pattern: LongArray) {
    OFF("Off", longArrayOf()),
    DOUBLE_TAP("Double Tap", longArrayOf(0, 120, 90, 140)),
    URGENT_PULSE("Urgent Pulse", longArrayOf(0, 220, 100, 220, 100, 280))
}

data class MonitorSettings(
    val notificationDashboardEnabled: Boolean = true,
    val autoRotateEnabled: Boolean = true,
    val lowQuotaWarningPercent: Int = 15,
    val notifyOnAutoRotate: Boolean = true,
    val notifyOnLowQuota: Boolean = true,
    val notifyOnAllExhausted: Boolean = true,
    val alertUrgency: AlertUrgency = AlertUrgency.URGENT,
    val vibrationStyle: VibrationStyle = VibrationStyle.DOUBLE_TAP,
    val customAlertTitle: String = "Claude Key Rotated",
    val customAlertTemplate: String = "Switched {from} -> {to} ({reason})",
    val showTokensInNotification: Boolean = true,
    val autoResetCooldownMinutes: Int = 60
)

class MonitorPreferencesRepository(private val context: Context) {

    val settings: Flow<MonitorSettings> = context.relayKeyDataStore.data.map { prefs ->
        MonitorSettings(
            notificationDashboardEnabled = prefs[KEY_DASHBOARD_ENABLED] ?: true,
            autoRotateEnabled = prefs[KEY_AUTO_ROTATE] ?: true,
            lowQuotaWarningPercent = prefs[KEY_LOW_QUOTA_PCT] ?: 15,
            notifyOnAutoRotate = prefs[KEY_NOTIFY_AUTO_ROTATE] ?: true,
            notifyOnLowQuota = prefs[KEY_NOTIFY_LOW_QUOTA] ?: true,
            notifyOnAllExhausted = prefs[KEY_NOTIFY_ALL_EXHAUSTED] ?: true,
            alertUrgency = prefs[KEY_ALERT_URGENCY]
                ?.let { runCatching { AlertUrgency.valueOf(it) }.getOrNull() }
                ?: AlertUrgency.URGENT,
            vibrationStyle = prefs[KEY_VIBRATION_STYLE]
                ?.let { runCatching { VibrationStyle.valueOf(it) }.getOrNull() }
                ?: VibrationStyle.DOUBLE_TAP,
            customAlertTitle = prefs[KEY_CUSTOM_TITLE] ?: "Claude Key Rotated",
            customAlertTemplate = prefs[KEY_CUSTOM_TEMPLATE] ?: "Switched {from} -> {to} ({reason})",
            showTokensInNotification = prefs[KEY_SHOW_TOKENS_NOTIF] ?: true,
            autoResetCooldownMinutes = prefs[KEY_COOLDOWN_MINUTES] ?: 60
        )
    }

    suspend fun update(transform: (MonitorSettings) -> MonitorSettings) {
        context.relayKeyDataStore.edit { prefs ->
            val current = MonitorSettings(
                notificationDashboardEnabled = prefs[KEY_DASHBOARD_ENABLED] ?: true,
                autoRotateEnabled = prefs[KEY_AUTO_ROTATE] ?: true,
                lowQuotaWarningPercent = prefs[KEY_LOW_QUOTA_PCT] ?: 15,
                notifyOnAutoRotate = prefs[KEY_NOTIFY_AUTO_ROTATE] ?: true,
                notifyOnLowQuota = prefs[KEY_NOTIFY_LOW_QUOTA] ?: true,
                notifyOnAllExhausted = prefs[KEY_NOTIFY_ALL_EXHAUSTED] ?: true,
                alertUrgency = prefs[KEY_ALERT_URGENCY]
                    ?.let { runCatching { AlertUrgency.valueOf(it) }.getOrNull() }
                    ?: AlertUrgency.URGENT,
                vibrationStyle = prefs[KEY_VIBRATION_STYLE]
                    ?.let { runCatching { VibrationStyle.valueOf(it) }.getOrNull() }
                    ?: VibrationStyle.DOUBLE_TAP,
                customAlertTitle = prefs[KEY_CUSTOM_TITLE] ?: "Claude Key Rotated",
                customAlertTemplate = prefs[KEY_CUSTOM_TEMPLATE] ?: "Switched {from} -> {to} ({reason})",
                showTokensInNotification = prefs[KEY_SHOW_TOKENS_NOTIF] ?: true,
                autoResetCooldownMinutes = prefs[KEY_COOLDOWN_MINUTES] ?: 60
            )
            val updated = transform(current)
            prefs[KEY_DASHBOARD_ENABLED] = updated.notificationDashboardEnabled
            prefs[KEY_AUTO_ROTATE] = updated.autoRotateEnabled
            prefs[KEY_LOW_QUOTA_PCT] = updated.lowQuotaWarningPercent.coerceIn(5, 50)
            prefs[KEY_NOTIFY_AUTO_ROTATE] = updated.notifyOnAutoRotate
            prefs[KEY_NOTIFY_LOW_QUOTA] = updated.notifyOnLowQuota
            prefs[KEY_NOTIFY_ALL_EXHAUSTED] = updated.notifyOnAllExhausted
            prefs[KEY_ALERT_URGENCY] = updated.alertUrgency.name
            prefs[KEY_VIBRATION_STYLE] = updated.vibrationStyle.name
            prefs[KEY_CUSTOM_TITLE] = updated.customAlertTitle
            prefs[KEY_CUSTOM_TEMPLATE] = updated.customAlertTemplate
            prefs[KEY_SHOW_TOKENS_NOTIF] = updated.showTokensInNotification
            prefs[KEY_COOLDOWN_MINUTES] = updated.autoResetCooldownMinutes.coerceIn(1, 1440)
        }
    }

    companion object {
        private val KEY_DASHBOARD_ENABLED = booleanPreferencesKey("dashboard_enabled")
        private val KEY_AUTO_ROTATE = booleanPreferencesKey("auto_rotate")
        private val KEY_LOW_QUOTA_PCT = intPreferencesKey("low_quota_pct")
        private val KEY_NOTIFY_AUTO_ROTATE = booleanPreferencesKey("notify_auto_rotate")
        private val KEY_NOTIFY_LOW_QUOTA = booleanPreferencesKey("notify_low_quota")
        private val KEY_NOTIFY_ALL_EXHAUSTED = booleanPreferencesKey("notify_all_exhausted")
        private val KEY_ALERT_URGENCY = stringPreferencesKey("alert_urgency")
        private val KEY_VIBRATION_STYLE = stringPreferencesKey("vibration_style")
        private val KEY_CUSTOM_TITLE = stringPreferencesKey("custom_title")
        private val KEY_CUSTOM_TEMPLATE = stringPreferencesKey("custom_template")
        private val KEY_SHOW_TOKENS_NOTIF = booleanPreferencesKey("show_tokens_notif")
        private val KEY_COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
    }
}
