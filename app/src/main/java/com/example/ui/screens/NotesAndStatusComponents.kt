package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CrewMessageEntity
import com.example.data.prefs.PresenceStatus
import com.example.ui.CrewMemberPresence
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral

val NOTE_CATEGORIES = listOf("Rant", "Life", "Doing", "Vent", "Win")
private val NOTE_REACTIONS = listOf("🫂", "❤️", "😭", "🔥", "😂")
private val QUICK_THOUGHTS = listOf(
    "Need coffee ☕",
    "Cramming 📚",
    "Free to hang!",
    "Taking a nap 😴",
    "Stressed rn 😭",
    "Offline for a bit"
)

fun statusAccentColor(status: PresenceStatus): Color = when (status) {
    PresenceStatus.ONLINE -> MintPulse
    PresenceStatus.STUDYING -> ElectricSky
    PresenceStatus.BUSY -> SunsetCoral
    PresenceStatus.SLEEPING -> LavenderPop
    PresenceStatus.CHILLING -> MintPulse
    PresenceStatus.WORKING -> ElectricSky
    PresenceStatus.GAMING -> LavenderPop
    PresenceStatus.EATING -> GoldenAmber
    PresenceStatus.OFFLINE -> Color(0xFF94A3B8)
}

fun noteCategoryAccent(category: String): Color = when (category.lowercase()) {
    "rant" -> SunsetCoral
    "life" -> MintPulse
    "doing" -> ElectricSky
    "vent" -> LavenderPop
    "win" -> GoldenAmber
    else -> LavenderPop
}

fun noteCategoryDisplay(category: String): String = when (category.lowercase()) {
    "rant" -> "💢 Rant"
    "life" -> "🌱 Life Update"
    "doing" -> "⚡ Doing Now"
    "vent" -> "🫧 Vent"
    "win" -> "🏆 Small Win"
    else -> "📝 $category"
}

@Composable
fun ActiveStatusRowBar(
    presences: List<CrewMemberPresence>,
    myName: String,
    onUpdateMyStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ordered = remember(presences, myName) {
        val mine = presences.filter { it.name == myName }
        val others = presences.filterNot { it.name == myName }
        mine + others
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Crew Active Statuses",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(
                onClick = onUpdateMyStatus,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Set Status", style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ordered.forEachIndexed { idx, presence ->
                val isMe = presence.name == myName
                val accent = statusAccentColor(presence.status)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMe) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        width = if (isMe) 1.4.dp else 1.dp,
                        color = accent.copy(alpha = if (isMe) 0.65f else 0.35f)
                    ),
                    modifier = Modifier
                        .width(146.dp)
                        .minimumInteractiveComponentSize()
                        .then(if (isMe) Modifier.testTag("my_active_status_chip") else Modifier)
                        .clickable(enabled = isMe) { onUpdateMyStatus() }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                EmojiAvatar(
                                    emoji = presence.emoji,
                                    colorIndex = idx % 6,
                                    size = 38.dp,
                                    photoUri = presence.photoUri
                                )
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "${presence.name} (You)" else presence.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${presence.status.emoji} ${presence.status.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            text = presence.thoughtBubble.ifBlank { presence.status.hint },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateStatusDialog(
    currentStatus: PresenceStatus,
    currentThought: String,
    onSave: (PresenceStatus, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentStatus) }
    var thought by remember { mutableStateOf(currentThought) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Your Status") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Let your crew know if you're online, sleeping, studying, busy, or offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PresenceStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selected == st,
                            onClick = { selected = st },
                            label = { Text("${st.emoji} ${st.label}") },
                            modifier = Modifier.testTag("status_option_${st.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = thought,
                    onValueChange = { thought = it.take(120) },
                    label = { Text("What are you up to? (Optional)") },
                    placeholder = { Text(selected.hint) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_thought_input")
                )
                Text("Quick moods", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QUICK_THOUGHTS.forEach { preset ->
                        FilterChip(
                            selected = thought == preset,
                            onClick = { thought = preset },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selected, thought) },
                modifier = Modifier.testTag("save_status_button")
            ) {
                Text("Update Status")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoteRantCard(
    note: CrewMessageEntity,
    authorPresence: CrewMemberPresence?,
    isMe: Boolean,
    onReact: (String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = note.refLabel.removePrefix("NOTE:").ifBlank { "Life" }
    val accent = noteCategoryAccent(category)
    val status = authorPresence?.status ?: PresenceStatus.ONLINE
    val statusAccent = statusAccentColor(status)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                EmojiAvatar(
                    emoji = note.senderEmoji,
                    colorIndex = if (isMe) 0 else 2,
                    size = 42.dp,
                    photoUri = authorPresence?.photoUri
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isMe) "${note.senderName} (You)" else note.senderName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TagPill("${status.emoji} ${status.label}", statusAccent)
                    }
                    Text(
                        text = formatDateTimeShort(note.createdAtMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TagPill(noteCategoryDisplay(category), accent)
            }

            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NOTE_REACTIONS.forEach { emoji ->
                        val active = emoji in note.reactions
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (active) accent.copy(alpha = 0.22f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .border(
                                    width = if (active) 1.dp else 0.dp,
                                    color = if (active) accent else Color.Transparent,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { onReact(emoji) }
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = if (active) 15.sp else 13.sp)
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share note",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete note",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostNoteRantDialog(
    members: List<String>,
    defaultAuthor: String,
    onPost: (category: String, content: String, author: String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf("Rant") }
    var content by remember { mutableStateOf("") }
    var author by remember(defaultAuthor) { mutableStateOf(defaultAuthor) }

    val hint = when (category) {
        "Rant" -> "Let it all out — traffic, work, school, annoying stuff…"
        "Life" -> "How's life going lately? Any big or tiny updates?"
        "Doing" -> "What are you up to right now?"
        "Vent" -> "Need to get something off your chest with the crew?"
        else -> "Share a win or good news today!"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Note or Rant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("What kind of update is this?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NOTE_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(noteCategoryDisplay(cat)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(950) },
                    label = { Text("Your note") },
                    placeholder = { Text(hint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )
                if (members.size > 1) {
                    Text("Posting as", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        members.forEach { m ->
                            FilterChip(
                                selected = author == m,
                                onClick = { author = m },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPost(category, content, author) },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("submit_note_button")
            ) {
                Text("Post to Crew")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
