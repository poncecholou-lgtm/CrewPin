package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.ROUTE_CHAT
import com.example.ui.ROUTE_CREW
import com.example.ui.ROUTE_HANGOUT
import com.example.ui.ROUTE_MAP
import com.example.ui.ROUTE_VAULT
import com.example.ui.crewNavTabDescriptors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val DAILY_PROMPTS = listOf(
    "Coffee or tea right now",
    "Last song you played",
    "Desk or room view",
    "Small win today",
    "Current snack pick",
    "Best photo this week",
    "Weekend plan idea"
)

val CREW_BINGO_TILES = listOf(
    "Late night drive",
    "Try new cafe",
    "Movie night",
    "Split ramen",
    "Photo dump",
    "Karaoke night",
    "Walk & talk",
    "Board games",
    "Shared playlist"
)

private val BINGO_LINES = listOf(
    listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
    listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
    listOf(0, 4, 8), listOf(2, 4, 6)
)

internal fun parseCheckedBingo(csv: String): Set<Int> =
    csv.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it in 0..8 }.toSet()

private fun hasCompletedBingo(checked: Set<Int>): Boolean =
    BINGO_LINES.any { line -> line.all { it in checked } }

internal fun todayPrompt(): String {
    val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    return DAILY_PROMPTS[dayOfYear % DAILY_PROMPTS.size]
}

private fun todayDateKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

/**
 * Clean, minimal-emoji Crew Rituals module inspired by Linear/Notion/BeReal:
 * Daily check-in streak, interactive 3x3 Crew Bingo card, and Weekly Recap trigger.
 */
@Composable
fun CrewRitualsCard(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    val prompt = remember { todayPrompt() }
    val todayKey = remember { todayDateKey() }
    val checkedToday = settings.lastCheckInDay == todayKey
    val checkedTiles = remember(settings.bingoCheckedCsv) { parseCheckedBingo(settings.bingoCheckedCsv) }
    val hasBingo = remember(checkedTiles) { hasCompletedBingo(checkedTiles) }
    var showRecap by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crew_rituals_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Rituals",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = { showRecap = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("open_weekly_recap_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoGraph,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recap", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Daily check-in streak row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (settings.streakCount > 0) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = if (settings.streakCount > 0) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${settings.streakCount}d",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (settings.streakCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Daily Prompt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { viewModel.checkInDailyStreak(prompt) },
                        enabled = !checkedToday,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("streak_check_in_button")
                    ) {
                        Text(if (checkedToday) "Done" else "Check In", maxLines = 1)
                    }
                }
            }

            // 3x3 Crew Bingo header + grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Hangout Bingo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${checkedTiles.size}/9",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasBingo) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = "BINGO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (checkedTiles.isNotEmpty()) {
                    TextButton(
                        onClick = { viewModel.resetBingo() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.testTag("crew_bingo_grid")
            ) {
                CREW_BINGO_TILES.chunked(3).forEachIndexed { rowIdx, rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowItems.forEachIndexed { colIdx, label ->
                            val tileIdx = rowIdx * 3 + colIdx
                            val stamped = tileIdx in checkedTiles
                            Surface(
                                onClick = { viewModel.toggleBingoTile(tileIdx) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (stamped) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (stamped) 1.25.dp else 1.dp,
                                    color = if (stamped) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.45f)
                                    .testTag("bingo_tile_$tileIdx")
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        if (stamped) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Completed",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 11.sp,
                                                lineHeight = 13.sp,
                                                fontWeight = if (stamped) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = if (stamped) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecap) {
        WeeklyRecapDialog(
            uiState = uiState,
            checkedBingoCount = checkedTiles.size,
            onDismiss = { showRecap = false }
        )
    }
}

@Composable
fun WeeklyRecapDialog(
    uiState: CrewPinUiState,
    checkedBingoCount: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val crewName = uiState.settings.crewName
    val stats = remember(uiState, checkedBingoCount) {
        listOf(
            "Messages" to uiState.chatMessages.size.toString(),
            "Notes" to uiState.crewNotes.size.toString(),
            "Memes" to uiState.jokes.size.toString(),
            "Quotes" to uiState.quotes.size.toString(),
            "Memories" to uiState.memories.size.toString(),
            "Tracks" to uiState.jamTracks.size.toString(),
            "Streak" to "${uiState.settings.streakCount}d",
            "Bingo" to "$checkedBingoCount/9"
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("weekly_recap_dialog"),
        title = {
            Column {
                Text(
                    text = "WEEKLY RECAP",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.5.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = crewName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Snapshot of what your crew built and shared recently.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                stats.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { (label, value) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val summary = buildString {
                        appendLine("$crewName — Weekly Recap")
                        stats.forEach { (k, v) -> appendLine("$k: $v") }
                    }
                    CrewShareHelper.shareText(context, "$crewName Recap", summary)
                }
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private data class QuickJumpEntry(
    val section: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val action: () -> Unit
)

/**
 * Raycast / Discord-style Quick Jump palette accessible from the persistent top bar.
 * Lets users reach any tab (including hidden tabs), crew, station, or setting instantly.
 */
@Composable
fun QuickJumpDialog(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onNavigateRoute: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showRecap by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val allEntries = remember(uiState.crews, uiState.settings.crewName) {
        buildList {
            // Navigation tabs (works even if hidden from bottom bar)
            crewNavTabDescriptors().forEach { tab ->
                add(
                    QuickJumpEntry(
                        section = "Navigate",
                        title = tab.label,
                        subtitle = "Open ${tab.label}",
                        icon = tab.icon,
                        action = {
                            onNavigateRoute(tab.route)
                            onDismiss()
                        }
                    )
                )
            }
            // Quick actions
            add(
                QuickJumpEntry(
                    section = "Actions",
                    title = "Weekly Recap",
                    subtitle = "View crew stats & share summary",
                    icon = Icons.Default.AutoGraph,
                    action = { showRecap = true }
                )
            )
            add(
                QuickJumpEntry(
                    section = "Actions",
                    title = "Appearance & Navigation",
                    subtitle = "Theme, accent color, tab bar layout",
                    icon = Icons.Default.Palette,
                    action = {
                        onDismiss()
                        onOpenSettings()
                    }
                )
            )
            add(
                QuickJumpEntry(
                    section = "Actions",
                    title = "Customize Tabs",
                    subtitle = "Reorder, hide, or pick launch screen",
                    icon = Icons.Default.Tune,
                    action = {
                        onDismiss()
                        onOpenSettings()
                    }
                )
            )
            // Chill Music stations (City Pop & OPM Chill first!)
            CHILL_STATIONS.take(4).forEach { station ->
                add(
                    QuickJumpEntry(
                        section = "Stations",
                        title = station.title,
                        subtitle = station.subtitle,
                        icon = Icons.Default.MusicNote,
                        action = {
                            viewModel.loadChillStation(station.id, station.query)
                            onNavigateRoute(ROUTE_HANGOUT)
                            onDismiss()
                        }
                    )
                )
            }
            // Vault items (Notes, Memories, Quotes, Memes, Capsules)
            uiState.crewNotes.take(10).forEach { note ->
                add(
                    QuickJumpEntry(
                        section = "Vault · Note",
                        title = note.content,
                        subtitle = note.senderName,
                        icon = Icons.Default.AutoAwesome,
                        action = {
                            onNavigateRoute(ROUTE_VAULT)
                            onDismiss()
                        }
                    )
                )
            }
            uiState.memories.take(10).forEach { mem ->
                add(
                    QuickJumpEntry(
                        section = "Vault · Memory",
                        title = mem.title,
                        subtitle = mem.locationLabel.ifBlank { mem.story.take(40) },
                        icon = Icons.Default.AutoAwesome,
                        action = {
                            onNavigateRoute(ROUTE_VAULT)
                            onDismiss()
                        }
                    )
                )
            }
            uiState.quotes.take(10).forEach { quote ->
                add(
                    QuickJumpEntry(
                        section = "Vault · Quote",
                        title = quote.quoteText,
                        subtitle = quote.speakerName,
                        icon = Icons.Default.AutoAwesome,
                        action = {
                            onNavigateRoute(ROUTE_VAULT)
                            onDismiss()
                        }
                    )
                )
            }
            uiState.jokes.take(10).forEach { joke ->
                add(
                    QuickJumpEntry(
                        section = "Vault · Meme",
                        title = joke.title,
                        subtitle = joke.startedBy,
                        icon = Icons.Default.AutoAwesome,
                        action = {
                            onNavigateRoute(ROUTE_VAULT)
                            onDismiss()
                        }
                    )
                )
            }
            uiState.capsules.take(10).forEach { cap ->
                add(
                    QuickJumpEntry(
                        section = "Vault · Capsule",
                        title = cap.title,
                        subtitle = cap.createdBy,
                        icon = Icons.Default.AutoAwesome,
                        action = {
                            onNavigateRoute(ROUTE_VAULT)
                            onDismiss()
                        }
                    )
                )
            }
            // Crews
            uiState.crews.forEach { crew ->
                add(
                    QuickJumpEntry(
                        section = "Crews",
                        title = crew.name,
                        subtitle = "Switch server • ${crew.memberUids.size} members",
                        icon = Icons.Default.Groups,
                        action = {
                            viewModel.selectCrew(crew.id)
                            onNavigateRoute(ROUTE_CHAT)
                            onDismiss()
                        }
                    )
                )
            }
        }
    }

    val filtered = remember(query, allEntries) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allEntries
        else allEntries.filter {
            it.title.lowercase().contains(q) ||
                it.subtitle.lowercase().contains(q) ||
                it.section.lowercase().contains(q)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 28.dp)
                .testTag("quick_jump_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Quick Jump",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Quick Jump")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Jump to tab, station, crew, or setting") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_jump_search_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "No matches for \"$query\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(filtered) { entry ->
                            Surface(
                                onClick = entry.action,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(
                                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                                RoundedCornerShape(8.dp)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entry.section} • ${entry.subtitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecap) {
        val bingoCount = remember(uiState.settings.bingoCheckedCsv) {
            parseCheckedBingo(uiState.settings.bingoCheckedCsv).size
        }
        WeeklyRecapDialog(
            uiState = uiState,
            checkedBingoCount = bingoCount,
            onDismiss = {
                showRecap = false
                onDismiss()
            }
        )
    }
}
