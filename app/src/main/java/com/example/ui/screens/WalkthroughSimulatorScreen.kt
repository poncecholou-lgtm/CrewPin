package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextOverflow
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
    val stepLabel: String,
    val title: String,
    val detail: String,
    val tip: String,
    val icon: ImageVector,
    val accent: Color
)

private val WALKTHROUGH_STEPS = listOf(
    WalkthroughStep(
        stepLabel = "1 of 4",
        title = "Add Your Claude Keys",
        detail = "Open the Keys tab and paste your main Claude API key plus a backup key. RelayKey saves them safely on your phone and uses them from top to bottom.",
        tip = "Tip: You can add as many backup keys as you like.",
        icon = Icons.Default.Key,
        accent = TerracottaPrimary
    ),
    WalkthroughStep(
        stepLabel = "2 of 4",
        title = "We Watch Your Usage",
        detail = "Every time Claude replies, RelayKey automatically checks how much free allowance is left and shows a simple meter on your home screen.",
        tip = "Tip: You'll see a gentle warning before an account runs empty.",
        icon = Icons.Default.Speed,
        accent = EmeraldHealthy
    ),
    WalkthroughStep(
        stepLabel = "3 of 4",
        title = "Automatic Backup Switching",
        detail = "When your current key runs out, RelayKey switches to the next ready key right away and keeps your whole conversation going without starting over.",
        tip = "Tip: Zero lost messages—just keep chatting.",
        icon = Icons.Default.Autorenew,
        accent = AmberSecondary
    ),
    WalkthroughStep(
        stepLabel = "4 of 4",
        title = "Quick Notification Bar Controls",
        detail = "Pull down your phone's notification shade anytime to see which account is active, check what's left, or tap Next Key, Open Chat, or Pause.",
        tip = "Tip: Customize alerts and sounds in the Alerts tab.",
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
            // Clean, uncrowded top bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 2.dp
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("walkthrough_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "How It Works",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Simple guide & practice demo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Guide") },
                            modifier = Modifier.testTag("tab_walkthrough")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Try Demo") },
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
                    border = BorderStroke(1.dp, step.accent.copy(alpha = 0.35f)),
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
                                color = step.accent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Step ${step.stepLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = step.accent,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(step.accent.copy(alpha = 0.14f)),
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

                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(modifier = Modifier.height(10.dp))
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
                                text = step.tip,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }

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
                    Text("Back")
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
                        else "Try Demo"
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Want to see it switch automatically?",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Run a quick practice chat with fake accounts, or jump straight to adding your real Claude keys.",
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
                            Text("Try Demo")
                        }
                        OutlinedButton(
                            onClick = onOpenAccounts,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_real_key_from_guide_button")
                        ) {
                            Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Keys")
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
    var customPrompt by remember { mutableStateOf("Add a few good budget food spots for Day 1.") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Friendly Practice Notice
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = AmberSecondary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = AmberSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Practice demo — uses fake accounts only. Your real keys stay untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Clean Side-by-Side Account Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DemoAccountCard(
                    title = "Account 1",
                    subtitle = "Main key",
                    quotaPercent = state.primaryQuotaPercent,
                    status = state.primaryStatus,
                    modifier = Modifier.weight(1f)
                )
                DemoAccountCard(
                    title = "Account 2",
                    subtitle = "Backup key",
                    quotaPercent = state.backupQuotaPercent,
                    status = state.backupStatus,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Spacious Step Status Card (no touching labels!)
        item {
            val statusColor = when (state.stage) {
                SimulationStage.HIT_429 -> CrimsonExhausted
                SimulationStage.COMPLETED -> EmeraldHealthy
                SimulationStage.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> AmberSecondary
            }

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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "What Happened",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = state.stage.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val stages = listOf(
                            SimulationStage.SENDING_PRIMARY to "Send",
                            SimulationStage.HIT_429 to "Empty",
                            SimulationStage.PROMOTING_BACKUP to "Switch",
                            SimulationStage.REPLAYING_CONTEXT to "Reply",
                            SimulationStage.COMPLETED to "Done"
                        )
                        stages.forEach { (stepStage, shortName) ->
                            val reached = state.stage.ordinal >= stepStage.ordinal && state.stage != SimulationStage.IDLE
                            val isEmpty = stepStage == SimulationStage.HIT_429 && reached
                            val chipColor by animateColorAsState(
                                targetValue = when {
                                    isEmpty -> CrimsonExhausted
                                    reached -> EmeraldHealthy
                                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                label = "stage_color"
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (reached) chipColor.copy(alpha = 0.18f) else chipColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (reached) chipColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = shortName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                        color = if (reached) chipColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = state.stage.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Friendly Controls Card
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
                    OutlinedTextField(
                        value = customPrompt,
                        onValueChange = { customPrompt = it },
                        label = { Text("Sample message to send") },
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
                                text = "Send sample notification",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Preview what the switch alert looks like on your phone",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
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
                            onClick = {
                                if (state.stage == SimulationStage.COMPLETED) {
                                    onResetSimulation()
                                } else {
                                    onRunSimulation(customPrompt)
                                }
                            },
                            enabled = !state.isRunning,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("run_simulation_button")
                        ) {
                            Icon(
                                imageVector = if (state.stage == SimulationStage.COMPLETED) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                when {
                                    state.isRunning -> "Running…"
                                    state.stage == SimulationStage.COMPLETED -> "Try Again"
                                    else -> "Run Auto-Switch"
                                }
                            )
                        }
                        if (state.stage != SimulationStage.IDLE && state.stage != SimulationStage.COMPLETED) {
                            OutlinedButton(
                                onClick = onResetSimulation,
                                modifier = Modifier.testTag("reset_simulation_button")
                            ) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }
        }

        // Demo Chat Thread
        item {
            Text(
                text = "Example Chat",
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

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = onOpenAccounts,
                    modifier = Modifier.testTag("simulator_to_keys_button")
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ready? Add your real Claude keys")
                }
            }
        }
    }
}

@Composable
private fun DemoAccountCard(
    title: String,
    subtitle: String,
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
            color = status.accentColor().copy(alpha = if (status == AccountStatus.ACTIVE) 0.7f else 0.35f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            StatusPill(status = status)
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = status.accentColor(),
                trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$quotaPercent% left",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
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
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = AmberSecondary.copy(alpha = 0.35f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AmberSecondary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.4f)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = null,
                            tint = AmberSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = msg.accountBadge ?: "Switched account",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberSecondary,
                            maxLines = 1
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
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = msg.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!msg.accountBadge.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = EmeraldHealthy,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Answered by ${msg.accountBadge}",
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
