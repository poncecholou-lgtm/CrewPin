package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AlertUrgency
import com.example.data.prefs.MonitorSettings
import com.example.data.prefs.VibrationStyle
import com.example.ui.RelayKeyUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlertsScreen(
    uiState: RelayKeyUiState,
    onUpdateSettings: ((MonitorSettings) -> MonitorSettings) -> Unit,
    onSendTestAlert: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val previewTitle = settings.customAlertTitle
        .replace("{from}", "Personal")
        .replace("{to}", "Backup #1")
        .replace("{reason}", "429 Token Limit")
        .ifBlank { "Claude Key Rotated" }
    val previewBody = settings.customAlertTemplate
        .replace("{from}", "Personal")
        .replace("{to}", "Backup #1")
        .replace("{reason}", "429 Token Limit")
        .ifBlank { "Switched Personal -> Backup #1 (429 Token Limit)" }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Alert Studio",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Customize rotation alerts, cooldown recovery, and notification bar status dashboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Notification Bar Status Settings
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Notification Bar Dashboard",
                            style = MaterialTheme.typography.titleMedium
                        )
                        ToggleSettingRow(
                            title = "Show Persistent Status Dashboard",
                            subtitle = "Keep active key, token bar, and Next Key button pinned in notification shade",
                            checked = settings.notificationDashboardEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(notificationDashboardEnabled = enabled) }
                            }
                        )
                        ToggleSettingRow(
                            title = "Display Remaining Token Counter",
                            subtitle = "Show estimated token counts inside compact & expanded shade views",
                            checked = settings.showTokensInNotification,
                            onCheckedChange = { show ->
                                onUpdateSettings { it.copy(showTokensInNotification = show) }
                            }
                        )
                    }
                }
            }

            // Auto-Rotation & Thresholds
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Failover & Cooldown Rules",
                            style = MaterialTheme.typography.titleMedium
                        )
                        ToggleSettingRow(
                            title = "Seamless Auto-Failover",
                            subtitle = "Automatically switch to backup key and replay context on HTTP 429 / exhausted credits",
                            checked = settings.autoRotateEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(autoRotateEnabled = enabled) }
                            }
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Low-Quota Warning Threshold",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${settings.lowQuotaWarningPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.lowQuotaWarningPercent.toFloat(),
                                onValueChange = { value ->
                                    onUpdateSettings {
                                        it.copy(lowQuotaWarningPercent = value.roundToInt())
                                    }
                                },
                                valueRange = 5f..45f,
                                steps = 7
                            )
                        }

                        Text(
                            text = "Default Cooldown Recovery Window",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(15, 30, 60, 120).forEach { mins ->
                                FilterChip(
                                    selected = settings.autoResetCooldownMinutes == mins,
                                    onClick = {
                                        onUpdateSettings { it.copy(autoResetCooldownMinutes = mins) }
                                    },
                                    label = { Text("${mins}m") }
                                )
                            }
                        }
                    }
                }
            }

            // Custom Notification Alert Triggers & Style
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Custom Notification Alerts",
                            style = MaterialTheme.typography.titleMedium
                        )
                        ToggleSettingRow(
                            title = "Alert on Automatic Key Switch",
                            subtitle = "Notify whenever Claude hits token limit and switches backup",
                            checked = settings.notifyOnAutoRotate,
                            onCheckedChange = { v ->
                                onUpdateSettings { it.copy(notifyOnAutoRotate = v) }
                            }
                        )
                        ToggleSettingRow(
                            title = "Alert on Low Token Quota",
                            subtitle = "Warn before active account runs completely dry",
                            checked = settings.notifyOnLowQuota,
                            onCheckedChange = { v ->
                                onUpdateSettings { it.copy(notifyOnLowQuota = v) }
                            }
                        )
                        ToggleSettingRow(
                            title = "Alert When All Keys Exhausted",
                            subtitle = "High-priority notice when no healthy backups remain",
                            checked = settings.notifyOnAllExhausted,
                            onCheckedChange = { v ->
                                onUpdateSettings { it.copy(notifyOnAllExhausted = v) }
                            }
                        )

                        Text("Alert Priority", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AlertUrgency.entries.forEach { urgency ->
                                FilterChip(
                                    selected = settings.alertUrgency == urgency,
                                    onClick = {
                                        onUpdateSettings { it.copy(alertUrgency = urgency) }
                                    },
                                    label = { Text(urgency.label) }
                                )
                            }
                        }

                        Text("Vibration Pattern", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VibrationStyle.entries.forEach { vib ->
                                FilterChip(
                                    selected = settings.vibrationStyle == vib,
                                    onClick = {
                                        onUpdateSettings { it.copy(vibrationStyle = vib) }
                                    },
                                    label = { Text(vib.label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = settings.customAlertTitle,
                            onValueChange = { title ->
                                onUpdateSettings { it.copy(customAlertTitle = title) }
                            },
                            label = { Text("Custom Alert Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_alert_title_input")
                        )

                        OutlinedTextField(
                            value = settings.customAlertTemplate,
                            onValueChange = { tpl ->
                                onUpdateSettings { it.copy(customAlertTemplate = tpl) }
                            },
                            label = { Text("Message Template ({from}, {to}, {reason})") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_alert_template_input")
                        )

                        // Live Preview
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = previewTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = previewBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onSendTestAlert,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_test_alert_button")
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Test Alert to Notification Bar")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
