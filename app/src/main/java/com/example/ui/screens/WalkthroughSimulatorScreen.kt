package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountStatus
import com.example.ui.SimulationMessage
import com.example.ui.SimulationStage
import com.example.ui.SimulationUiState
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CrimsonExhausted
import com.example.ui.theme.EmeraldHealthy
import com.example.ui.theme.TerracottaPrimary
import kotlinx.coroutines.launch

private data class WalkthroughStep(
    val stepNumber: String,
    val title: String,
    val subtitle: String,
    val detail: String,
    val codeBadge: String,
    val icon: ImageVector,
    val accent: Color
)

private val WALKTHROUGH_STEPS = listOf(
    WalkthroughStep(
        stepNumber = "01",
        title = "Encrypted Key Vault & Priority Order",
        subtitle = "Store multiple Anthropic Console keys safely on-device",
        detail = "Add your primary and backup sk-ant-api03-... keys in the Keys tab. Each key is encrypted at rest using Android Keystore AES-GCM and ranked #1, #2, #3 to define the automatic failover sequence.",
        codeBadge = "AndroidKeystore • AES-256-GCM • Priority #1 → #N",
        icon = Icons.Default.Key,
        accent = TerracottaPrimary
    ),
    WalkthroughStep(
        stepNumber = "02",
        title = "Live Quota & Header Telemetry",
        subtitle = "Track remaining free tokens on every Claude response",
        detail = "After each message, RelayKey inspects Anthropic's ratelimit headers (tokens-remaining, requests-remaining, and reset timestamps) to keep your token gauge and low-quota warnings accurate.",
        codeBadge = "anthropic-ratelimit-tokens-remaining • usage.input+output",
        icon = Icons.Default.Speed,
        accent = EmeraldHealthy
    ),
    WalkthroughStep(
        stepNumber = "03",
        title = "Seamless 429 Failover & Context Replay",
        subtitle = "Switch keys mid-conversation with zero lost turns",
        detail = "When your active key returns HTTP 429 or runs out of credits, RelayKey marks it exhausted with a cooldown, promotes the next healthy backup, and immediately replays the full message history in-flight.",
        codeBadge = "HTTP 429 → Promote Backup → Replay messages[]",
        icon = Icons.Default.Autorenew,
        accent = AmberSecondary
    ),
    WalkthroughStep(
        stepNumber = "04",
        title = "Notification Bar Dashboard & Alerts",
        subtitle = "Monitor and rotate keys from anywhere on Android",
        detail = "The persistent notification bar dashboard displays your active key, remaining token bar, and backup count alongside Next Key, Open Chat, and Pause actions—plus customizable rotation alerts.",
        codeBadge = "Quick Status Shade • Next Key • Open Chat • Pause",
        icon = Icons.Default.NotificationsActive,
        accent = TerracottaPrimary
    )
)

@Composable
fun WalkthroughSimulatorScreen(
    simulationState: SimulationUiState,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onRunSimulation: (String) -> Unit,
    onResetSimulation: () -> Unit,
    onToggleFireRealAlert: (Boolean) -> Unit,
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Top Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("walkthrough_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Monitor"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "How RelayKey Works",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Interactive guide & 429 failover simulator",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selectedTab == 1) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AmberSecondary.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.45f)),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = null,
                                        tint = AmberSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "SIMULATION MODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberSecondary
                                    )
                                }
                            }
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Walkthrough") },
                            modifier = Modifier.testTag("tab_walkthrough")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("429 Simulator") },
                            modifier = Modifier.testTag("tab_simulator")
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                WalkthroughPagerContent(
                    onTrySimulator = { selectedTab = 1 },
                    onOpenAccounts = onOpenAccounts
                )
            } else {
                FailoverSimulatorContent(
                    state = simulationState,
                    onRunSimulation = onRunSimulation,
                    onResetSimulation = onResetSimulation,
                    onToggleFireRealAlert = onToggleFireRealAlert,
                    onOpenAccounts = onOpenAccounts
                )
            }
        }
    }
}

@Composable
private fun WalkthroughPagerContent(
    onTrySimulator: () -> Unit,
    onOpenAccounts: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { WALKTHROUGH_STEPS.size })
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val step = WALKTHROUGH_STEPS[page]
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, step.accent.copy(alpha = 0.4f)),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = step.accent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "STEP ${step.stepNumber} OF 04",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = step.accent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(step.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = step.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = step.subtitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = step.accent
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = step.detail,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = step.codeBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // Step Dots & Navigation
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                    },
                    enabled = pagerState.currentPage > 0
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Prev")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(WALKTHROUGH_STEPS.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (active) 22.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                                )
                        )
                    }
                }

                Button(
                    onClick = {
                        if (pagerState.currentPage < WALKTHROUGH_STEPS.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        } else {
                            onTrySimulator()
                        }
                    },
                    modifier = Modifier.testTag("walkthrough_next_button")
                ) {
                    Text(
                        if (pagerState.currentPage < WALKTHROUGH_STEPS.lastIndex) "Next"
                        else "Simulate"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        // Action CTAs
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Ready to see failover in action?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Test an isolated HTTP 429 switch in the simulator or jump to Key Vault to connect your Anthropic Console API keys.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTrySimulator,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_simulator_from_guide_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Try 429 Simulator")
                        }
                        OutlinedButton(
                            onClick = onOpenAccounts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_real_key_from_guide_button")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Real Key")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FailoverSimulatorContent(
    state: SimulationUiState,
    onRunSimulation: (String) -> Unit,
    onResetSimulation: () -> Unit,
    onToggleFireRealAlert: (Boolean) -> Unit,
    onOpenAccounts: () -> Unit
) {
    var customPrompt by remember { mutableStateOf("Now add Room caching without interrupting this chat.") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Explicit Simulation Mode Notice
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = AmberSecondary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = AmberSecondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Isolated Simulation Sandbox: Uses virtual keys only. Your real Anthropic Console keys and live chats are never modified.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Dual Sandbox Key Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SandboxKeyCard(
                    title = "Sandbox Primary",
                    maskedKey = "sk-ant-demo•••10a1",
                    quotaPercent = state.primaryQuotaPercent,
                    status = state.primaryStatus,
                    modifier = Modifier.weight(1f)
                )
                SandboxKeyCard(
                    title = "Sandbox Backup #1",
                    maskedKey = "sk-ant-demo•••88b4",
                    quotaPercent = state.backupQuotaPercent,
                    status = state.backupStatus,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Pipeline Stage Visualizer
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Failover Pipeline",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = state.stage.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = when (state.stage) {
                                SimulationStage.HIT_429 -> CrimsonExhausted
                                SimulationStage.COMPLETED -> EmeraldHealthy
                                SimulationStage.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> AmberSecondary
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stages = listOf(
                            SimulationStage.SENDING_PRIMARY to "Send",
                            SimulationStage.HIT_429 to "429 Hit",
                            SimulationStage.PROMOTING_BACKUP to "Switch",
                            SimulationStage.REPLAYING_CONTEXT to "Replay",
                            SimulationStage.COMPLETED to "Done"
                        )
                        stages.forEach { (stepStage, shortName) ->
                            val reached = state.stage.ordinal >= stepStage.ordinal && state.stage != SimulationStage.IDLE
                            val isHit429 = stepStage == SimulationStage.HIT_429 && reached
                            val chipColor by animateColorAsState(
                                targetValue = when {
                                    isHit429 -> CrimsonExhausted
                                    reached -> EmeraldHealthy
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                label = "stage_color"
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (reached) chipColor.copy(alpha = 0.2f) else chipColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (reached) chipColor else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                        color = if (reached) chipColor else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = state.stage.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Controls
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        label = { Text("Simulated Follow-Up Prompt") },
                        enabled = !state.isRunning,
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("simulator_prompt_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Dispatch Real Alert Notification",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Fires a [Simulation] alert using your Alert Studio template",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.fireRealAlert,
                            onCheckedChange = onToggleFireRealAlert,
                            enabled = !state.isRunning
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onRunSimulation(customPrompt) },
                            enabled = !state.isRunning && state.stage != SimulationStage.COMPLETED,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("run_simulation_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (state.isRunning) "Simulating…"
                                else if (state.stage == SimulationStage.COMPLETED) "Completed"
                                else "Trigger 429 Failover"
                            )
                        }
                        OutlinedButton(
                            onClick = onResetSimulation,
                            modifier = Modifier.testTag("reset_simulation_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Reset")
                        }
                    }
                }
            }
        }

        // Sandbox Conversation Timeline
        item {
            Text(
                text = "Simulated Conversation Thread",
                style = MaterialTheme.typography.titleMedium
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    state.messages.forEach { msg ->
                        SimulationMessageRow(msg)
                    }
                }
            }
        }

        // Bottom CTA to add real keys
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onOpenAccounts,
                    modifier = Modifier.testTag("simulator_to_keys_button")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Configure Real Anthropic Keys")
                }
            }
        }
    }
}

@Composable
private fun SandboxKeyCard(
    title: String,
    maskedKey: String,
    quotaPercent: Int,
    status: AccountStatus,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (quotaPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "sandbox_quota"
    )
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (status == AccountStatus.ACTIVE) 1.5.dp else 1.dp,
            color = status.accentColor().copy(alpha = if (status == AccountStatus.ACTIVE) 0.75f else 0.35f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            StatusPill(status = status)
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = maskedKey,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = status.accentColor(),
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$quotaPercent% tokens left",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SimulationMessageRow(msg: SimulationMessage) {
    when (msg.role) {
        "switch" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AmberSecondary.copy(alpha = 0.35f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AmberSecondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.45f)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = AmberSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Seamless Switch • ${msg.accountBadge ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberSecondary
                        )
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AmberSecondary.copy(alpha = 0.35f)
                )
            }
        }
        "user" -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp, 16.dp, 4.dp, 16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Text(
                        text = msg.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
        else -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 4.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.widthIn(max = 420.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!msg.accountBadge.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldHealthy,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = msg.accountBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
