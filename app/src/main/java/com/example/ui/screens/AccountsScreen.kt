package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountStatus
import com.example.data.local.ApiAccountEntity
import com.example.data.local.ApiProvider
import com.example.ui.RelayKeyUiState

@Composable
fun AccountsScreen(
    uiState: RelayKeyUiState,
    onAddAccount: (label: String, rawKey: String, model: String, tokenBudget: Long, provider: ApiProvider) -> Unit,
    onUpdateAccount: (id: Long, label: String, newRawKey: String?, model: String, tokenBudget: Long, provider: ApiProvider?) -> Unit,
    onDeleteAccount: (Long) -> Unit,
    onSetActiveAccount: (Long) -> Unit,
    onTogglePauseAccount: (Long) -> Unit,
    onResetQuota: (Long) -> Unit,
    onMovePriority: (Long, Boolean) -> Unit,
    onVerifyAccount: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditorFor by remember { mutableStateOf<ApiAccountEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Your Keys",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Used from top to bottom. Stored privately on your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.accounts.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "No Keys Added Yet",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add a free OpenRouter or Gemini key (no card needed) — or a Claude key. Add a backup key so chats keep going automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.testTag("empty_add_key_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Key")
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(uiState.accounts, key = { _, item -> item.id }) { index, account ->
                    AccountCard(
                        account = account,
                        rank = index + 1,
                        canMoveUp = index > 0,
                        canMoveDown = index < uiState.accounts.lastIndex,
                        isVerifying = uiState.verifyingAccountId == account.id,
                        onSetActive = { onSetActiveAccount(account.id) },
                        onVerify = { onVerifyAccount(account.id) },
                        onTogglePause = { onTogglePauseAccount(account.id) },
                        onResetQuota = { onResetQuota(account.id) },
                        onMoveUp = { onMovePriority(account.id, true) },
                        onMoveDown = { onMovePriority(account.id, false) },
                        onEdit = { showEditorFor = account },
                        onDelete = { onDeleteAccount(account.id) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_account_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add API key")
        }
    }

    if (showAddDialog) {
        AccountEditorDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { label, key, model, budget, provider ->
                onAddAccount(label, key, model, budget, provider)
                showAddDialog = false
            }
        )
    }

    showEditorFor?.let { account ->
        AccountEditorDialog(
            existing = account,
            onDismiss = { showEditorFor = null },
            onSave = { label, key, model, budget, provider ->
                onUpdateAccount(account.id, label, key.ifBlank { null }, model, budget, provider)
                showEditorFor = null
            }
        )
    }
}

@Composable
private fun AccountCard(
    account: ApiAccountEntity,
    rank: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isVerifying: Boolean,
    onSetActive: () -> Unit,
    onVerify: () -> Unit,
    onTogglePause: () -> Unit,
    onResetQuota: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isActive = account.status == AccountStatus.ACTIVE || account.status == AccountStatus.LOW_QUOTA
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.surfaceContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
        ),
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) account.status.accentColor().copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.testTag("account_card_${account.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = account.label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            ProviderBadge(provider = account.provider)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${account.maskedKey} • ${modelDisplayName(account.preferredModel)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(status = account.status)
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { account.remainingRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = account.status.accentColor(),
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatTokens(account.tokensRemainingEstimate)} / ${formatTokens(account.tokenBudget)} left",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (account.status == AccountStatus.EXHAUSTED) {
                        formatCooldownRemaining(account.cooldownUntilEpochMs)
                    } else {
                        "Used ${formatTokens(account.tokensUsedTotal)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!account.lastError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = account.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isActive && account.status != AccountStatus.PAUSED && account.status != AccountStatus.INVALID_KEY) {
                        OutlinedButton(
                            onClick = onSetActive,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Use Now", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (account.status == AccountStatus.EXHAUSTED || account.status == AccountStatus.LOW_QUOTA) {
                        OutlinedButton(
                            onClick = onResetQuota,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Reset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onVerify, enabled = !isVerifying) {
                        if (isVerifying) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Verify API key",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                        Icon(
                            imageVector = Icons.Default.ArrowUpward,
                            contentDescription = "Move priority up",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                        Icon(
                            imageVector = Icons.Default.ArrowDownward,
                            contentDescription = "Move priority down",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            imageVector = if (account.status == AccountStatus.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (account.status == AccountStatus.PAUSED) "Resume key" else "Pause key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete key",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountEditorDialog(
    existing: ApiAccountEntity?,
    onDismiss: () -> Unit,
    onSave: (label: String, rawKey: String, model: String, tokenBudget: Long, provider: ApiProvider) -> Unit
) {
    var selectedProvider by remember {
        mutableStateOf(existing?.provider ?: ApiProvider.OPENROUTER)
    }
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var rawKey by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var selectedModel by remember {
        mutableStateOf(existing?.preferredModel ?: ApiProvider.OPENROUTER.defaultModel)
    }
    var budgetText by remember {
        mutableStateOf((existing?.tokenBudget ?: 100_000L).toString())
    }

    val providerModels = modelsForProvider(selectedProvider)
    val isSaveValid = label.isNotBlank() && (existing != null || rawKey.trim().length >= 8)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (existing == null) "Add API Key" else "Edit API Key")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Service", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ApiProvider.entries.forEach { provider ->
                        FilterChip(
                            selected = selectedProvider == provider,
                            onClick = {
                                selectedProvider = provider
                                val allowed = modelsForProvider(provider).map { it.first }
                                if (selectedModel !in allowed) {
                                    selectedModel = provider.defaultModel
                                }
                            },
                            label = { Text(provider.displayName, maxLines = 1) },
                            modifier = Modifier.testTag("provider_chip_${provider.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = selectedProvider.keyHelp,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Name") },
                    placeholder = { Text("e.g., Free Main, Backup #1") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_label_input")
                )

                OutlinedTextField(
                    value = rawKey,
                    onValueChange = { rawKey = it },
                    label = {
                        Text(
                            if (existing == null) "${selectedProvider.badge} API Key"
                            else "New Key (leave blank to keep ${existing.maskedKey})"
                        )
                    },
                    placeholder = { Text(selectedProvider.keyPlaceholder) },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(
                                imageVector = if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle key visibility"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_key_input")
                )

                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { input -> budgetText = input.filter { it.isDigit() } },
                    label = { Text("Local Token Estimate") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_budget_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(25_000L, 50_000L, 100_000L, 250_000L).forEach { preset ->
                        FilterChip(
                            selected = budgetText.toLongOrNull() == preset,
                            onClick = { budgetText = preset.toString() },
                            label = { Text(formatTokens(preset)) }
                        )
                    }
                }

                Text("Default Model", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    providerModels.forEach { (id, name) ->
                        FilterChip(
                            selected = selectedModel == id,
                            onClick = { selectedModel = id },
                            label = { Text(name, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val budget = budgetText.toLongOrNull()?.coerceAtLeast(1_000L) ?: 100_000L
                    onSave(label.trim(), rawKey.trim(), selectedModel, budget, selectedProvider)
                },
                enabled = isSaveValid,
                modifier = Modifier.testTag("save_account_button")
            ) {
                Text(if (existing == null) "Add Key" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
