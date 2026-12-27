package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TagFaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.InsideJokeEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.QuoteEntity
import com.example.data.local.TimeCapsuleEntity
import com.example.data.media.ChatMediaHelper
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow
import com.example.ui.theme.crewFabShadow
import kotlinx.coroutines.launch

private val VAULT_TAGS = listOf("#CoreMemory", "#FoodTrip", "#Roadtrip", "#LateNight", "#Chaotic")

@Composable
fun VaultScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val spotifyAuthState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
    val noteMusicPickerState by viewModel.noteMusicPickerState.collectAsStateWithLifecycle()
    val noteAudioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Notes", "Memories", "Quotes", "Memes", "Capsules")

    var showNoteDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showJokeDialog by remember { mutableStateOf(false) }
    var showCapsuleDialog by remember { mutableStateOf(false) }
    var showQuizDialog by remember { mutableStateOf(false) }
    var revealCapsule by remember { mutableStateOf<TimeCapsuleEntity?>(null) }
    var selectedNoteCategory by remember { mutableStateOf<String?>(null) }
    var selectedMemoryTag by remember { mutableStateOf<String?>(null) }
    var selectedQuoteSpeaker by remember { mutableStateOf<String?>(null) }
    var selectedMemeFilter by remember { mutableStateOf("all") }
    var selectedCapsuleFilter by remember { mutableStateOf("all") }
    val quoteSpeakers = remember(uiState.quotes) {
        uiState.quotes.map { it.speakerName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }
    val tokens = CrewTheme.tokens

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (tokens.isSunny) Modifier.background(tokens.background) else Modifier),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            ScrollableTabRow(
                selectedTabIndex = tabIndex,
                edgePadding = 16.dp,
                containerColor = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.background,
                contentColor = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (tabIndex in tabPositions.indices) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
                            height = if (tokens.isSunny) 3.dp else 2.dp,
                            color = if (tokens.isSunny) tokens.primary else MaterialTheme.colorScheme.primary
                        )
                    }
                },
                divider = {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    val count = when (idx) {
                        0 -> uiState.crewNotes.size
                        1 -> uiState.memories.size
                        2 -> uiState.quotes.size
                        3 -> uiState.jokes.size
                        else -> uiState.capsules.size
                    }
                    val selected = tabIndex == idx
                    Tab(
                        selected = selected,
                        onClick = { tabIndex = idx },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontSize = if (tokens.isSunny) 14.sp else 14.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (tokens.isSunny) {
                                        if (selected) tokens.accentText else tokens.muted
                                    } else {
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                if (count > 0) {
                                    Text(
                                        text = count.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (selected && tokens.isSunny) FontWeight.Bold else FontWeight.Medium,
                                        color = if (tokens.isSunny) {
                                            if (selected) tokens.accentText else tokens.muted
                                        } else {
                                            if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("vault_tab_${title.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("vault_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Disappears after 24h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { showNoteDialog = true },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("post_note_button")
                                ) {
                                    Text("Post Note", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (tokens.isSunny) {
                                    VaultSunnyChip(
                                        label = "All (${uiState.crewNotes.size})",
                                        selected = selectedNoteCategory == null,
                                        onClick = { selectedNoteCategory = null }
                                    )
                                    NOTE_CATEGORIES.forEach { cat ->
                                        VaultSunnyChip(
                                            label = noteCategoryDisplay(cat),
                                            selected = selectedNoteCategory == cat,
                                            onClick = {
                                                selectedNoteCategory = if (selectedNoteCategory == cat) null else cat
                                            }
                                        )
                                    }
                                } else {
                                    FilterChip(
                                        selected = selectedNoteCategory == null,
                                        onClick = { selectedNoteCategory = null },
                                        label = { Text("All (${uiState.crewNotes.size})", maxLines = 1) }
                                    )
                                    NOTE_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = selectedNoteCategory == cat,
                                            onClick = {
                                                selectedNoteCategory = if (selectedNoteCategory == cat) null else cat
                                            },
                                            label = { Text(noteCategoryDisplay(cat), maxLines = 1) }
                                        )
                                    }
                                }
                            }
                        }
                        val shownNotes = if (selectedNoteCategory == null) {
                            uiState.crewNotes
                        } else {
                            uiState.crewNotes.filter { note ->
                                val noteCat = note.refLabel.removePrefix("NOTE:").lowercase()
                                if (selectedNoteCategory.equals("Rant", ignoreCase = true)) {
                                    noteCat == "rant" || noteCat == "vent"
                                } else {
                                    noteCat == selectedNoteCategory?.lowercase()
                                }
                            }
                        }
                        if (shownNotes.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "No notes right now",
                                    subtitle = "Share a thought or song — notes disappear after 24 hours.",
                                    ctaLabel = "Post Note",
                                    onCta = { showNoteDialog = true }
                                )
                            }
                        } else {
                            val presenceByName = uiState.memberPresences.associateBy { it.name }
                            items(shownNotes, key = { it.id }) { note ->
                                val cat = note.refLabel.removePrefix("NOTE:").ifBlank { "Life" }
                                NoteRantCard(
                                    note = note,
                                    authorPresence = presenceByName[note.senderName],
                                    isMe = note.senderName == uiState.settings.myName,
                                    avatarPhotoUri = uiState.resolveMemberPhotoUrl(note.userId, note.senderName),
                                    avatarDefaultChoice = uiState.resolveMemberAvatarChoice(note.userId, note.senderName),
                                    onOpenAuthor = {
                                        viewModel.openMemberProfile(
                                            com.example.data.local.MemberProfileTarget(
                                                userId = note.userId.ifBlank {
                                                    uiState.publicProfileFor("", note.senderName)?.userId.orEmpty()
                                                },
                                                fallbackName = note.senderName,
                                                fallbackEmoji = note.senderEmoji,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice(note.userId, note.senderName),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl(note.userId, note.senderName),
                                                originScreen = "vault"
                                            )
                                        )
                                    },
                                    onReact = { emoji -> viewModel.toggleReaction(note, emoji) },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            "${note.senderName}'s $cat Note",
                                            "${note.senderEmoji} ${note.senderName} (${noteCategoryDisplay(cat)}):\n${note.content}"
                                        )
                                    },
                                    onDelete = { viewModel.deleteChatMessage(note.id) }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (uiState.memories.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.AutoAwesome,
                                    title = "Start Your Memory Vault",
                                    subtitle = "Pin a favorite photo, story, and location tag. Every memory also shows up on your Hangout Map!",
                                    ctaLabel = "Pin Memory",
                                    onCta = { showMemoryDialog = true }
                                )
                            }
                        } else {
                            // Tag filter chips for easy browsing
                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (tokens.isSunny) {
                                        VaultSunnyChip(
                                            label = "All (${uiState.memories.size})",
                                            selected = selectedMemoryTag == null,
                                            onClick = { selectedMemoryTag = null }
                                        )
                                        VAULT_TAGS.forEach { tag ->
                                            VaultSunnyChip(
                                                label = tag,
                                                selected = selectedMemoryTag == tag,
                                                onClick = {
                                                    selectedMemoryTag = if (selectedMemoryTag == tag) null else tag
                                                }
                                            )
                                        }
                                    } else {
                                        FilterChip(
                                            selected = selectedMemoryTag == null,
                                            onClick = { selectedMemoryTag = null },
                                            label = { Text("All (${uiState.memories.size})") }
                                        )
                                        VAULT_TAGS.forEach { tag ->
                                            FilterChip(
                                                selected = selectedMemoryTag == tag,
                                                onClick = {
                                                    selectedMemoryTag = if (selectedMemoryTag == tag) null else tag
                                                },
                                                label = { Text(tag) }
                                            )
                                        }
                                    }
                                }
                            }
                            // Throwback spotlight (oldest memory)
                            if (uiState.memories.size >= 2 && selectedMemoryTag == null) {
                                val oldest = uiState.memories.last()
                                item {
                                    val spotTokens = CrewTheme.tokens
                                    Card(
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (spotTokens.isSunny) spotTokens.badgeBg else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        ),
                                        border = if (spotTokens.isSunny) null else BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.35f)),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (spotTokens.isSunny) {
                                                CrewIcon(
                                                    name = "time",
                                                    contentDescription = null,
                                                    tint = spotTokens.badgeText,
                                                    size = 20.dp
                                                )
                                            } else {
                                                Text("🕰️")
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Throwback Spotlight",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (spotTokens.isSunny) spotTokens.badgeText else GoldenAmber
                                                )
                                                Text(
                                                    text = "${oldest.title} • ${formatDateShort(oldest.createdAtMs)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (spotTokens.isSunny) spotTokens.promptCardTitle else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val shownMemories = if (selectedMemoryTag == null) {
                                uiState.memories
                            } else {
                                uiState.memories.filter { it.tag == selectedMemoryTag }
                            }
                            if (shownMemories.isEmpty() && selectedMemoryTag != null) {
                                item {
                                    CrewEmptyCard(
                                        icon = Icons.Default.AutoAwesome,
                                        title = "No Memories for $selectedMemoryTag",
                                        subtitle = "Try another tag or clear the filter to view all crew memories.",
                                        ctaLabel = "Show All",
                                        onCta = { selectedMemoryTag = null }
                                    )
                                }
                            }
                            items(shownMemories, key = { it.id }) { mem ->
                                MemoryCard(
                                    memory = mem,
                                    onOpenAuthor = {
                                        viewModel.openMemberProfile(
                                            com.example.data.local.MemberProfileTarget(
                                                userId = uiState.publicProfileFor("", mem.addedBy)?.userId.orEmpty(),
                                                fallbackName = mem.addedBy,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice("", mem.addedBy),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl("", mem.addedBy),
                                                originScreen = "vault"
                                            )
                                        )
                                    },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            mem.title,
                                            "📸 ${mem.title} (${mem.tag})\n${mem.story}\n${if (mem.locationLabel.isNotBlank()) "📍 ${mem.locationLabel}" else ""}"
                                        )
                                    },
                                    onDelete = { viewModel.deleteMemory(mem.id) }
                                )
                            }
                        }
                    }

                    2 -> {
                        if (uiState.quotes.size >= 2) {
                            item {
                                FilledTonalButton(
                                    onClick = { showQuizDialog = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_quote_quiz_button")
                                ) {
                                    Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Play \"Guess Who Said It?\"")
                                }
                            }
                        }
                        if (uiState.quotes.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.FormatQuote,
                                    title = "No Quotes Yet",
                                    subtitle = "Capture iconic out-of-context quotes from your friends. Once you have 2+, unlock the Guess Who Said It quiz!",
                                    ctaLabel = "Save Quote",
                                    onCta = { showQuoteDialog = true }
                                )
                            }
                        } else {
                            if (quoteSpeakers.size > 1) {
                                item {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (tokens.isSunny) {
                                            VaultSunnyChip(
                                                label = "All (${uiState.quotes.size})",
                                                selected = selectedQuoteSpeaker == null,
                                                onClick = { selectedQuoteSpeaker = null }
                                            )
                                            quoteSpeakers.forEach { speaker ->
                                                VaultSunnyChip(
                                                    label = speaker,
                                                    selected = selectedQuoteSpeaker == speaker,
                                                    onClick = {
                                                        selectedQuoteSpeaker = if (selectedQuoteSpeaker == speaker) null else speaker
                                                    }
                                                )
                                            }
                                        } else {
                                            FilterChip(
                                                selected = selectedQuoteSpeaker == null,
                                                onClick = { selectedQuoteSpeaker = null },
                                                label = { Text("All (${uiState.quotes.size})") }
                                            )
                                            quoteSpeakers.forEach { speaker ->
                                                FilterChip(
                                                    selected = selectedQuoteSpeaker == speaker,
                                                    onClick = {
                                                        selectedQuoteSpeaker = if (selectedQuoteSpeaker == speaker) null else speaker
                                                    },
                                                    label = { Text(speaker) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            val shownQuotes = if (selectedQuoteSpeaker == null) {
                                uiState.quotes
                            } else {
                                uiState.quotes.filter { it.speakerName.trim().equals(selectedQuoteSpeaker, ignoreCase = true) }
                            }
                            if (shownQuotes.isEmpty() && selectedQuoteSpeaker != null) {
                                item {
                                    CrewEmptyCard(
                                        icon = Icons.Default.FormatQuote,
                                        title = "No Quotes from $selectedQuoteSpeaker",
                                        subtitle = "Clear the speaker filter to view all crew quotes.",
                                        ctaLabel = "Show All",
                                        onCta = { selectedQuoteSpeaker = null }
                                    )
                                }
                            }
                            items(shownQuotes, key = { it.id }) { quote ->
                                QuoteCard(
                                    quote = quote,
                                    onOpenAuthor = {
                                        viewModel.openMemberProfile(
                                            com.example.data.local.MemberProfileTarget(
                                                userId = uiState.publicProfileFor("", quote.speakerName)?.userId.orEmpty(),
                                                fallbackName = quote.speakerName,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice("", quote.speakerName),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl("", quote.speakerName),
                                                originScreen = "vault"
                                            )
                                        )
                                    },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            "Crew Quote",
                                            "\"${quote.quoteText}\"\n— ${quote.speakerName}" +
                                                if (quote.contextNote.isNotBlank()) " (${quote.contextNote})" else ""
                                        )
                                    },
                                    onDelete = { viewModel.deleteQuote(quote.id) }
                                )
                            }
                        }
                    }

                    3 -> {
                        if (uiState.jokes.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.TagFaces,
                                    title = "Crew Memes & Stickers",
                                    subtitle = "Drop stickers, GIFs, funny photos, or inside jokes with the crew and tap +1 Laugh every time it hits.",
                                    ctaLabel = "Post a Meme",
                                    onCta = { showJokeDialog = true }
                                )
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("all" to "All", "funny" to "Funny", "mine" to "Mine").forEach { (key, label) ->
                                        if (tokens.isSunny) {
                                            VaultSunnyChip(
                                                label = label,
                                                selected = selectedMemeFilter == key,
                                                onClick = { selectedMemeFilter = key }
                                            )
                                        } else {
                                            FilterChip(
                                                selected = selectedMemeFilter == key,
                                                onClick = { selectedMemeFilter = key },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                            val shownJokes = when (selectedMemeFilter) {
                                "funny" -> uiState.jokes.filter { joke ->
                                    joke.useCount > 0 || parseMemeBackstory(joke.backstory).kind != MemeMediaKind.PLAIN
                                }
                                "mine" -> uiState.jokes.filter { joke ->
                                    joke.startedBy.equals(uiState.settings.myName, ignoreCase = true)
                                }
                                else -> uiState.jokes
                            }
                            if (shownJokes.isEmpty() && selectedMemeFilter != "all") {
                                item {
                                    CrewEmptyCard(
                                        icon = Icons.Default.TagFaces,
                                        title = if (selectedMemeFilter == "mine") "No Memes Posted by You" else "No Filtered Memes Yet",
                                        subtitle = "Clear the filter to see every meme and sticker in your crew vault.",
                                        ctaLabel = "Show All",
                                        onCta = { selectedMemeFilter = "all" }
                                    )
                                }
                            }
                            items(shownJokes, key = { it.id }) { joke ->
                                val parsedMeme = remember(joke.backstory) { parseMemeBackstory(joke.backstory) }
                                MemeCard(
                                    meme = joke,
                                    onPlusOne = { viewModel.incrementJoke(joke.id) },
                                    onOpenAuthor = {
                                        viewModel.openMemberProfile(
                                            com.example.data.local.MemberProfileTarget(
                                                userId = uiState.publicProfileFor("", joke.startedBy)?.userId.orEmpty(),
                                                fallbackName = joke.startedBy,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice("", joke.startedBy),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl("", joke.startedBy),
                                                originScreen = "vault"
                                            )
                                        )
                                    },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            joke.title,
                                            "😂 ${joke.title}\n${parsedMeme.caption.ifBlank { parsedMeme.stickerTag }}\n(${joke.useCount}x laughs • by ${joke.startedBy})"
                                        )
                                    },
                                    onDelete = { viewModel.deleteJoke(joke.id) }
                                )
                            }
                        }
                    }

                    4 -> {
                        if (uiState.capsules.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.Lock,
                                    title = "Lock a Time Capsule",
                                    subtitle = "Write a note or save a photo for your future selves — it stays sealed until the unlock date.",
                                    ctaLabel = "Create Capsule",
                                    onCta = { showCapsuleDialog = true }
                                )
                            }
                        } else {
                            val nowMs = System.currentTimeMillis()
                            val lockedCount = uiState.capsules.count { !it.opened && nowMs < it.unlockAtMs }
                            val unlockedCount = uiState.capsules.size - lockedCount
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf(
                                        "all" to "All (${uiState.capsules.size})",
                                        "locked" to "Locked ($lockedCount)",
                                        "unlocked" to "Unlocked ($unlockedCount)"
                                    ).forEach { (key, label) ->
                                        if (tokens.isSunny) {
                                            VaultSunnyChip(
                                                label = label,
                                                selected = selectedCapsuleFilter == key,
                                                onClick = { selectedCapsuleFilter = key }
                                            )
                                        } else {
                                            FilterChip(
                                                selected = selectedCapsuleFilter == key,
                                                onClick = { selectedCapsuleFilter = key },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                            val shownCapsules = when (selectedCapsuleFilter) {
                                "locked" -> uiState.capsules.filter { !it.opened && nowMs < it.unlockAtMs }
                                "unlocked" -> uiState.capsules.filter { it.opened || nowMs >= it.unlockAtMs }
                                else -> uiState.capsules
                            }
                            if (shownCapsules.isEmpty() && selectedCapsuleFilter != "all") {
                                item {
                                    CrewEmptyCard(
                                        icon = if (selectedCapsuleFilter == "locked") Icons.Default.Lock else Icons.Default.LockOpen,
                                        title = if (selectedCapsuleFilter == "locked") "No Locked Capsules" else "No Unlocked Capsules Yet",
                                        subtitle = "Clear the filter to see all sealed and ready capsules.",
                                        ctaLabel = "Show All",
                                        onCta = { selectedCapsuleFilter = "all" }
                                    )
                                }
                            }
                            items(shownCapsules, key = { it.id }) { cap ->
                                TimeCapsuleCard(
                                    capsule = cap,
                                    onOpenAuthor = {
                                        viewModel.openMemberProfile(
                                            com.example.data.local.MemberProfileTarget(
                                                userId = uiState.publicProfileFor("", cap.createdBy)?.userId.orEmpty(),
                                                fallbackName = cap.createdBy,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice("", cap.createdBy),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl("", cap.createdBy),
                                                originScreen = "vault"
                                            )
                                        )
                                    },
                                    onOpen = {
                                        viewModel.openCapsule(cap)
                                        revealCapsule = cap.copy(opened = true)
                                    },
                                    onDelete = { viewModel.deleteCapsule(cap.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (tabIndex != 0) {
            if (tokens.isSunny) {
                val fabShape = RoundedCornerShape(16.dp)
                Surface(
                    onClick = {
                        when (tabIndex) {
                            1 -> showMemoryDialog = true
                            2 -> showQuoteDialog = true
                            3 -> showJokeDialog = true
                            else -> showCapsuleDialog = true
                        }
                    },
                    shape = fabShape,
                    color = tokens.primary,
                    contentColor = tokens.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                        .size(52.dp)
                        .crewFabShadow(fabShape, tokens)
                        .testTag("vault_add_fab")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CrewIcon(
                            name = "add",
                            contentDescription = "Add to Vault",
                            tint = tokens.onPrimary,
                            size = 24.dp
                        )
                    }
                }
            } else {
                FloatingActionButton(
                    onClick = {
                        when (tabIndex) {
                            1 -> showMemoryDialog = true
                            2 -> showQuoteDialog = true
                            3 -> showJokeDialog = true
                            else -> showCapsuleDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp)
                        .testTag("vault_add_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add to Vault")
                }
            }
        }
    }

    if (showNoteDialog) {
        InstagramNoteComposerDialog(
            authorName = uiState.settings.myName,
            authorEmoji = uiState.settings.myEmoji,
            authorPhotoUri = uiState.settings.profilePhotoUri,
            initialText = "",
            initialCategory = "Life",
            currentStatus = uiState.settings.presenceStatus,
            members = uiState.memberNames,
            spotifyState = spotifyAuthState,
            musicPickerState = noteMusicPickerState,
            audioState = noteAudioState,
            onOpenMusicPicker = { viewModel.loadNoteSongSuggestions() },
            onSearchSongs = { viewModel.searchNoteSongs(it) },
            onPreviewSong = { viewModel.toggleNoteSongPreview(it) },
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onToggleSpotifyAutoSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onRefreshSpotify = { viewModel.refreshSpotifyNowPlaying(manual = true) },
            onDismiss = {
                viewModel.stopAudioPreview()
                showNoteDialog = false
            },
            onShareNote = { text, category, author, status ->
                viewModel.stopAudioPreview()
                viewModel.shareNote(category, text, author, status)
                showNoteDialog = false
            }
        )
    }

    if (showStatusDialog) {
        InstagramNoteComposerDialog(
            authorName = uiState.settings.myName,
            authorEmoji = uiState.settings.myEmoji,
            authorPhotoUri = uiState.settings.profilePhotoUri,
            initialText = uiState.settings.noteBubble,
            initialCategory = "Doing",
            currentStatus = uiState.settings.presenceStatus,
            members = uiState.memberNames,
            spotifyState = spotifyAuthState,
            musicPickerState = noteMusicPickerState,
            audioState = noteAudioState,
            onOpenMusicPicker = { viewModel.loadNoteSongSuggestions() },
            onSearchSongs = { viewModel.searchNoteSongs(it) },
            onPreviewSong = { viewModel.toggleNoteSongPreview(it) },
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onToggleSpotifyAutoSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onRefreshSpotify = { viewModel.refreshSpotifyNowPlaying(manual = true) },
            onDismiss = {
                viewModel.stopAudioPreview()
                showStatusDialog = false
            },
            onShareNote = { text, category, author, status ->
                viewModel.stopAudioPreview()
                viewModel.shareNote(category, text, author, status)
                showStatusDialog = false
            }
        )
    }

    if (showMemoryDialog) {
        AddMemoryDialog(
            onDismiss = { showMemoryDialog = false },
            onSave = { title, story, photo, loc, tag ->
                val gps = CrewShareHelper.getBestLastKnownLocation(context)
                viewModel.addMemoryWithUpload(
                    context = context.applicationContext,
                    title = title,
                    story = story,
                    photoUri = photo,
                    locationLabel = loc,
                    tag = tag,
                    lat = gps?.latitude,
                    lng = gps?.longitude
                )
            }
        )
    }

    if (showQuoteDialog) {
        AddQuoteDialog(
            members = uiState.memberNames,
            onDismiss = { showQuoteDialog = false },
            onSave = { text, speaker, ctx, place ->
                viewModel.addQuote(text, speaker, ctx, place)
                showQuoteDialog = false
            }
        )
    }

    if (showJokeDialog) {
        AddMemeDialog(
            members = uiState.memberNames,
            onDismiss = { showJokeDialog = false },
            onSave = { title, modeKind, localMediaUri, externalGifUrl, stickerEmoji, stickerTag, caption, startedBy ->
                viewModel.addMemeWithUpload(
                    context = context.applicationContext,
                    title = title,
                    modeKind = modeKind,
                    localMediaUri = localMediaUri,
                    externalGifUrl = externalGifUrl,
                    stickerEmoji = stickerEmoji,
                    stickerTag = stickerTag,
                    caption = caption,
                    startedBy = startedBy
                )
            }
        )
    }

    if (showCapsuleDialog) {
        AddCapsuleDialog(
            onDismiss = { showCapsuleDialog = false },
            onSave = { title, message, photo, unlockMs ->
                viewModel.addCapsuleWithUpload(
                    context = context.applicationContext,
                    title = title,
                    message = message,
                    photoUri = photo,
                    unlockAtMs = unlockMs
                )
            }
        )
    }

    if (showQuizDialog) {
        GuessSpeakerQuizDialog(
            quotes = uiState.quotes,
            members = uiState.memberNames,
            onDismiss = { showQuizDialog = false }
        )
    }

    revealCapsule?.let { cap ->
        AlertDialog(
            onDismissRequest = { revealCapsule = null },
            title = { Text("🎉 ${cap.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!cap.photoUri.isNullOrBlank()) {
                        CrewAsyncImage(
                            model = cap.photoUri,
                            thumbnailModel = cap.thumbUri,
                            useThumbnailForDisplay = false,
                            contentDescription = cap.title,
                            contentScale = ContentScale.Crop,
                            aspectRatio = 16f / 10f,
                            shape = RoundedCornerShape(14.dp),
                            errorTag = "capsule_image_error_${cap.id}",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(cap.message, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "Sealed by ${cap.createdBy} on ${formatDateShort(cap.createdAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { revealCapsule = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun VaultSunnyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tokens = CrewTheme.tokens
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) tokens.softAccent else tokens.card,
        border = if (selected) null else BorderStroke(1.dp, tokens.border),
        modifier = Modifier.minimumInteractiveComponentSize()
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) tokens.accentText else tokens.muted,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MemoryCard(
    memory: MemoryEntity,
    onOpenAuthor: (() -> Unit)? = null,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            shape = cardShape,
            color = tokens.card,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!memory.photoUri.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = memory.photoUri,
                        thumbnailModel = memory.thumbUri,
                        useThumbnailForDisplay = true,
                        contentDescription = memory.title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 16f / 10f,
                        shape = RoundedCornerShape(tokens.imageRadius),
                        errorTag = "memory_image_error_${memory.id}",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.notePink.background
                    ) {
                        Text(
                            text = memory.tag,
                            style = BadgeTextStyle,
                            color = tokens.notePink.text,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = formatDateShort(memory.createdAtMs),
                        fontSize = 11.sp,
                        color = tokens.muted
                    )
                }
                Text(
                    text = memory.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.text
                )
                if (memory.story.isNotBlank()) {
                    Text(
                        text = memory.story,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = tokens.muted
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            if (memory.locationLabel.isNotBlank()) append("${memory.locationLabel} · ")
                            append("by ${memory.addedBy}")
                        },
                        fontSize = 12.sp,
                        color = tokens.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onOpenAuthor != null && memory.addedBy.isNotBlank()) {
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenAuthor)
                                } else Modifier
                            )
                    )
                    IconButton(onClick = onShare) {
                        CrewIcon("share", contentDescription = "Share memory", tint = tokens.muted, size = 18.dp)
                    }
                    IconButton(onClick = onDelete) {
                        CrewIcon("delete", contentDescription = "Delete memory", tint = tokens.muted, size = 18.dp)
                    }
                }
            }
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column {
            if (!memory.photoUri.isNullOrBlank()) {
                CrewAsyncImage(
                    model = memory.photoUri,
                    thumbnailModel = memory.thumbUri,
                    useThumbnailForDisplay = true,
                    contentDescription = memory.title,
                    contentScale = ContentScale.Crop,
                    aspectRatio = 16f / 10f,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    errorTag = "memory_image_error_${memory.id}",
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagPill(text = memory.tag, accent = SunsetCoral)
                    Text(
                        text = formatDateShort(memory.createdAtMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(memory.title, style = MaterialTheme.typography.titleLarge)
                if (memory.story.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = memory.story,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = buildString {
                            if (memory.locationLabel.isNotBlank()) append("📍 ${memory.locationLabel} • ")
                            append("by ${memory.addedBy}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (onOpenAuthor != null && memory.addedBy.isNotBlank()) {
                                    Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenAuthor)
                                } else Modifier
                            )
                    )
                    Row {
                        IconButton(onClick = onShare) {
                            Icon(Icons.Default.Share, contentDescription = "Share memory", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete memory", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteCard(
    quote: QuoteEntity,
    onOpenAuthor: (() -> Unit)? = null,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            shape = cardShape,
            color = tokens.card,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "“${quote.quoteText}”",
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    color = tokens.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "— ${quote.speakerName}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentText,
                            modifier = if (onOpenAuthor != null && quote.speakerName.isNotBlank()) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onOpenAuthor)
                            } else Modifier
                        )
                        val meta = listOf(quote.contextNote, quote.locationLabel, formatDateShort(quote.createdAtMs))
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")
                        Text(text = meta, fontSize = 11.sp, color = tokens.muted)
                    }
                    IconButton(onClick = onShare) {
                        CrewIcon("share", contentDescription = "Share quote", tint = tokens.muted, size = 18.dp)
                    }
                    IconButton(onClick = onDelete) {
                        CrewIcon("delete", contentDescription = "Delete quote", tint = tokens.muted, size = 18.dp)
                    }
                }
            }
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "“${quote.quoteText}”",
                style = MaterialTheme.typography.titleLarge,
                fontStyle = FontStyle.Italic
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "— ${quote.speakerName}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = if (onOpenAuthor != null && quote.speakerName.isNotBlank()) {
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenAuthor)
                        } else Modifier
                    )
                    val meta = listOf(quote.contextNote, quote.locationLabel, formatDateShort(quote.createdAtMs))
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share quote", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete quote", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun InsideJokeCard(
    joke: InsideJokeEntity,
    onPlusOne: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(joke.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TagPill(text = "${joke.useCount}x said", accent = GoldenAmber)
            }
            if (joke.backstory.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = joke.backstory,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FilledTonalButton(onClick = onPlusOne) {
                    Text("+1 Someone Said It")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare) {
                        Icon(Icons.Default.Share, contentDescription = "Share inside joke", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete inside joke", modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeCapsuleCard(
    capsule: TimeCapsuleEntity,
    onOpenAuthor: (() -> Unit)? = null,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val canUnlock = System.currentTimeMillis() >= capsule.unlockAtMs
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        val tile = when {
            capsule.opened -> tokens.tileMint
            canUnlock -> tokens.tileYellow
            else -> tokens.tilePurple
        }
        Surface(
            shape = cardShape,
            color = tokens.card,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(tokens.tileRadius))
                        .background(tile.background),
                    contentAlignment = Alignment.Center
                ) {
                    CrewIcon(
                        name = if (capsule.opened || canUnlock) "time" else "lock",
                        contentDescription = null,
                        tint = tile.content,
                        size = 20.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = capsule.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            capsule.opened -> "Opened · by ${capsule.createdBy}"
                            canUnlock -> "Ready to unlock!"
                            else -> "Unlocks ${formatDateTimeShort(capsule.unlockAtMs)}"
                        },
                        fontSize = 12.sp,
                        color = tokens.muted,
                        modifier = if (onOpenAuthor != null && capsule.createdBy.isNotBlank()) {
                            Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(onClick = onOpenAuthor)
                        } else Modifier
                    )
                }
                if (canUnlock || capsule.opened) {
                    Surface(
                        onClick = onOpen,
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.softAccent,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = if (capsule.opened) "View" else "Open",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentText,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    CrewIcon("delete", contentDescription = "Delete capsule", tint = tokens.muted, size = 18.dp)
                }
            }
        }
        return
    }

    val accent = when {
        capsule.opened -> MintPulse
        canUnlock -> GoldenAmber
        else -> LavenderPop
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (capsule.opened || canUnlock) Icons.Default.LockOpen else Icons.Default.Lock,
                    contentDescription = null,
                    tint = accent
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(capsule.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when {
                        capsule.opened -> "Opened • by ${capsule.createdBy}"
                        canUnlock -> "Ready to unlock!"
                        else -> "Unlocks ${formatDateTimeShort(capsule.unlockAtMs)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = if (onOpenAuthor != null && capsule.createdBy.isNotBlank()) {
                        Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenAuthor)
                    } else Modifier
                )
            }
            if (canUnlock || capsule.opened) {
                FilledTonalButton(onClick = onOpen) {
                    Text(if (capsule.opened) "View" else "Open")
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete capsule", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddMemoryDialog(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String?, String, String) -> Result<Unit>
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var story by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf(VAULT_TAGS.first()) }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = ChatMediaHelper.copyUriToInternalMedia(context, uri, "mem", "jpg")
                photoUri = copied.getOrNull()?.internalUriString ?: uri.toString()
                saveError = null
            }
        }
    }

    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("add_memory_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VaultSheetHeader(title = "Pin a Memory", enabled = !isSaving, onDismiss = onDismiss)
            OutlinedButton(
                enabled = !isSaving,
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (photoUri == null) "Add Photo (Optional)" else "Change Photo")
            }
            if (!photoUri.isNullOrBlank()) {
                CrewAsyncImage(
                    model = photoUri,
                    contentDescription = "Selected photo",
                    contentScale = ContentScale.Crop,
                    aspectRatio = 16f / 10f,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                enabled = !isSaving,
                label = { Text("Title") },
                placeholder = { Text("e.g., 2 AM Ramen Run") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = story,
                onValueChange = { story = it },
                enabled = !isSaving,
                label = { Text("What happened?") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                enabled = !isSaving,
                label = { Text("Place (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                VAULT_TAGS.forEach { t ->
                    FilterChip(
                        selected = tag == t,
                        enabled = !isSaving,
                        onClick = { tag = t },
                        label = { Text(t) }
                    )
                }
            }
            if (!saveError.isNullOrBlank()) {
                Text(
                    text = saveError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            saveError = null
                            val res = onSave(title.trim(), story.trim(), photoUri, locationLabel.trim(), tag)
                            isSaving = false
                            res.onSuccess { onDismiss() }
                                .onFailure { err -> saveError = err.message ?: "Could not save memory." }
                        }
                    },
                    enabled = !isSaving && title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_memory_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = tokens.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending...")
                    } else {
                        Text("Pin It", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddQuoteDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }
    var speaker by remember { mutableStateOf(members.firstOrNull() ?: "You") }
    var contextNote by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("add_quote_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VaultSheetHeader(title = "Save Quote", enabled = true, onDismiss = onDismiss)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("What did they say?") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = speaker,
                onValueChange = { speaker = it },
                label = { Text("Who said it?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                members.forEach { m ->
                    FilterChip(selected = speaker == m, onClick = { speaker = m }, label = { Text(m) })
                }
            }
            OutlinedTextField(
                value = contextNote,
                onValueChange = { contextNote = it },
                label = { Text("Context (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Place (Optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(text, speaker, contextNote, locationLabel) },
                    enabled = text.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_quote_button")
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddJokeDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var backstory by remember { mutableStateOf("") }
    var startedBy by remember { mutableStateOf(members.firstOrNull() ?: "Crew") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("add_joke_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VaultSheetHeader(title = "New Inside Joke", enabled = true, onDismiss = onDismiss)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Joke Name") },
                placeholder = { Text("e.g., \"5 minutes away\"") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = backstory,
                onValueChange = { backstory = it },
                label = { Text("Backstory / Lore") },
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Started by", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                members.forEach { m ->
                    FilterChip(selected = startedBy == m, onClick = { startedBy = m }, label = { Text(m) })
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(title, backstory, startedBy) },
                    enabled = title.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_joke_button")
                ) {
                    Text("Add", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddCapsuleDialog(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String?, Long) -> Result<Unit>
) {
    val context = LocalContext.current
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<String?>(null) }
    var offsetMs by remember { mutableLongStateOf(7L * 24 * 60 * 60_000L) }
    var isSaving by remember { mutableStateOf(false) }
    var saveError by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val copied = ChatMediaHelper.copyUriToInternalMedia(context, uri, "cap", "jpg")
                photoUri = copied.getOrNull()?.internalUriString ?: uri.toString()
                saveError = null
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!isSaving) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("add_capsule_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VaultSheetHeader(title = "Seal a Time Capsule", enabled = !isSaving, onDismiss = onDismiss)
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                enabled = !isSaving,
                label = { Text("Capsule Title") },
                placeholder = { Text("e.g., Next Year's Birthday") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                enabled = !isSaving,
                label = { Text("Secret Message for Later") },
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedButton(
                enabled = !isSaving,
                onClick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (photoUri == null) "Attach Photo (Optional)" else "Change Photo")
            }
            if (!photoUri.isNullOrBlank()) {
                CrewAsyncImage(
                    model = photoUri,
                    contentDescription = "Selected capsule photo",
                    contentScale = ContentScale.Crop,
                    aspectRatio = 16f / 10f,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text("Unlock in", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    60_000L to "1 min",
                    24L * 60 * 60_000L to "1 day",
                    7L * 24 * 60 * 60_000L to "1 week",
                    30L * 24 * 60 * 60_000L to "1 month",
                    365L * 24 * 60 * 60_000L to "1 year"
                ).forEach { (ms, label) ->
                    FilterChip(
                        selected = offsetMs == ms,
                        enabled = !isSaving,
                        onClick = { offsetMs = ms },
                        label = { Text(label) }
                    )
                }
            }
            if (!saveError.isNullOrBlank()) {
                Text(
                    text = saveError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            saveError = null
                            val res = onSave(title.trim(), message.trim(), photoUri, System.currentTimeMillis() + offsetMs)
                            isSaving = false
                            res.onSuccess { onDismiss() }
                                .onFailure { err -> saveError = err.message ?: "Could not seal capsule." }
                        }
                    },
                    enabled = !isSaving && title.isNotBlank() && message.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("save_capsule_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = tokens.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sending...")
                    } else {
                        Text("Seal It", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSheetHeader(
    title: String,
    enabled: Boolean,
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
        )
        IconButton(onClick = onDismiss, enabled = enabled) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = tokens.muted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuessSpeakerQuizDialog(
    quotes: List<QuoteEntity>,
    members: List<String>,
    onDismiss: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var guessed by remember { mutableStateOf<String?>(null) }
    val current = quotes[index % quotes.size]
    val choices = remember(current.id, members) {
        (members + quotes.map { it.speakerName } + current.speakerName)
            .distinct()
            .take(4)
            .let { if (current.speakerName in it) it else it.drop(1) + current.speakerName }
            .sorted()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Guess Who Said It?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "“${current.quoteText}”",
                    style = MaterialTheme.typography.titleLarge,
                    fontStyle = FontStyle.Italic
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { person ->
                        FilterChip(
                            selected = guessed == person,
                            onClick = { guessed = person },
                            label = { Text(person) }
                        )
                    }
                }
                if (guessed != null) {
                    val correct = guessed == current.speakerName
                    Text(
                        text = if (correct) "🎯 Spot on! It was ${current.speakerName}." else "😅 Nope! It was ${current.speakerName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (correct) MintPulse else SunsetCoral
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                guessed = null
                index = (index + 1) % quotes.size
            }) {
                Text("Next Quote")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}
