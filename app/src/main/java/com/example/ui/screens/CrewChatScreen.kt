package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChatKind
import com.example.data.local.CrewMessageEntity
import com.example.data.prefs.CrewPetKind
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral

private val QUICK_REACTIONS = listOf("❤️", "😂", "🔥", "😭", "👑")
private val STARTER_CHIPS = listOf(
    "Who's free? 🙌",
    "Drop a Soundtrip song! 🎧",
    "On my way! 🚗",
    "Home safe 💚"
)

@Composable
fun CrewChatScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by rememberSaveable { mutableStateOf("") }
    var activeSender by remember(uiState.settings.myName) { mutableStateOf(uiState.settings.myName) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val shownMessages = uiState.visibleChatMessages

    LaunchedEffect(shownMessages.size) {
        if (shownMessages.isNotEmpty()) {
            listState.animateScrollToItem(shownMessages.lastIndex)
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 740.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ElectricSky.copy(alpha = 0.14f),
                                LavenderPop.copy(alpha = 0.14f),
                                MintPulse.copy(alpha = 0.10f)
                            )
                        )
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AnimatedCrewPet(
                        pet = uiState.settings.petKind,
                        size = 46.dp,
                        onPetTapped = {
                            val next = CrewPetKind.entries[(uiState.settings.petKind.ordinal + 1) % CrewPetKind.entries.size]
                            viewModel.setPetKind(next)
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${uiState.settings.crewName} Chat", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Messages, soundtrips, movies & safe check-ins",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val recent = shownMessages.takeLast(10)
                                .joinToString("\n") { "${it.senderEmoji} ${it.senderName}: ${it.content}" }
                                .ifBlank { "Join ${uiState.settings.crewName} on CrewPin!" }
                            CrewShareHelper.shareText(context, "${uiState.settings.crewName} Recap", recent)
                        },
                        modifier = Modifier.testTag("chat_share_recap_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share chat recap")
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ActiveStatusRowBar(
                presences = uiState.memberPresences,
                myName = uiState.settings.myName,
                onUpdateMyStatus = { showStatusDialog = true },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            if (shownMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AnimatedCrewPet(pet = CrewPetKind.CAT, isVibing = true, size = 66.dp)
                            AnimatedCrewPet(pet = CrewPetKind.DOG, isVibing = true, size = 66.dp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Say hi to your crew!", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap any quick message below to start, or watch memories, songs, and check-ins appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_lazy_column"),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(shownMessages, key = { it.id }) { msg ->
                        CrewMessageBubble(
                            message = msg,
                            isMe = msg.senderName == uiState.settings.myName,
                            onReact = { emoji -> viewModel.toggleReaction(msg, emoji) }
                        )
                    }
                }
            }

            // Starter quick-reply chips, sender chip bar & composer
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 3.dp) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = false,
                            onClick = { showNoteDialog = true },
                            label = { Text("📝 Note / Rant", maxLines = 1) },
                            modifier = Modifier.testTag("chat_post_note_chip")
                        )
                        STARTER_CHIPS.forEach { starter ->
                            FilterChip(
                                selected = false,
                                onClick = { viewModel.sendChat(starter, activeSender) },
                                label = { Text(starter, maxLines = 1) }
                            )
                        }
                    }

                    if (uiState.memberNames.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Posting as:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            uiState.memberNames.forEach { member ->
                                FilterChip(
                                    selected = activeSender == member,
                                    onClick = { activeSender = member },
                                    label = { Text(member, maxLines = 1) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Drop a message…") },
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("crew_chat_input")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                val text = draft
                                draft = ""
                                viewModel.sendChat(text, activeSender)
                            },
                            enabled = draft.isNotBlank(),
                            modifier = Modifier.testTag("crew_chat_send")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
                        }
                    }
                }
            }
        }
    }

    if (showStatusDialog) {
        UpdateStatusDialog(
            currentStatus = uiState.settings.presenceStatus,
            currentThought = uiState.settings.noteBubble,
            onDismiss = { showStatusDialog = false },
            onSave = { status, thought ->
                viewModel.updatePresenceStatus(status, thought)
                showStatusDialog = false
            }
        )
    }

    if (showNoteDialog) {
        PostNoteRantDialog(
            members = uiState.memberNames,
            defaultAuthor = activeSender,
            onDismiss = { showNoteDialog = false },
            onPost = { category, content, author ->
                viewModel.postCrewNote(category, content, author)
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun CrewMessageBubble(
    message: CrewMessageEntity,
    isMe: Boolean,
    onReact: (String) -> Unit
) {
    val isEvent = message.chatKind != ChatKind.TEXT
    val eventAccent = when (message.chatKind) {
        ChatKind.HOME_SAFE -> MintPulse
        ChatKind.COME_THROUGH -> ElectricSky
        ChatKind.MEMORY -> SunsetCoral
        ChatKind.JAM -> GoldenAmber
        ChatKind.MOVIE -> ElectricSky
        ChatKind.EXPENSE -> GoldenAmber
        ChatKind.TEXT -> SunsetCoral
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isEvent) Alignment.CenterHorizontally else if (isMe) Alignment.End else Alignment.Start
    ) {
        if (isEvent) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = eventAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, eventAccent.copy(alpha = 0.4f)),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(message.senderEmoji, fontSize = 18.sp)
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        if (message.refLabel.isNotBlank()) {
                            Text(
                                text = message.refLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = eventAccent
                            )
                        }
                        Text(message.content, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 500.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMe) 18.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 18.dp
                        )
                    )
                    .background(
                        if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                if (!isMe) {
                    Text(
                        text = "${message.senderEmoji} ${message.senderName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SunsetCoral
                    )
                }
                if (message.refLabel.startsWith("NOTE:")) {
                    val cat = message.refLabel.removePrefix("NOTE:").ifBlank { "Life" }
                    Spacer(modifier = Modifier.height(2.dp))
                    TagPill(
                        text = noteCategoryDisplay(cat),
                        accent = if (isMe) MaterialTheme.colorScheme.onPrimary else noteCategoryAccent(cat)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = formatTimeOnly(message.createdAtMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMe) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Compact emoji reaction bar
        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QUICK_REACTIONS.forEach { emoji ->
                val active = emoji in message.reactions
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .clickable { onReact(emoji) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = if (active) 14.sp else 12.sp)
                }
            }
        }
    }
}
