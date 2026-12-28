package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.music.MusicSearchResult
import com.example.ui.components.CrewAsyncImage
import com.example.data.music.PreviewPlayerState
import com.example.data.prefs.PresenceStatus
import com.example.ui.CrewMemberPresence
import com.example.ui.NoteMusicPickerUiState
import com.example.ui.SpotifyAuthUiState
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SunsetCoral

private val NOTE_REPLY_QUICK_EMOJIS = listOf("😂", "😍", "😭", "🔥", "❤️")

private enum class ComposerSheetMode { MUSIC, TAG_LOCATION, STATUS, AUDIENCE }

/**
 * Redesigned New Note composer matching mockup:
 * preview bubble + char counter at top, equal-width Song / Place / Mood chips,
 * free-space scrollable results list, and sticky "Crew · disappears in 24h" + green Share bar
 * pinned cleanly above the keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InstagramNoteComposerDialog(
    authorName: String,
    authorEmoji: String,
    authorPhotoUri: String?,
    initialText: String = "",
    initialCategory: String = "Life",
    currentStatus: PresenceStatus = PresenceStatus.ONLINE,
    members: List<String> = emptyList(),
    spotifyState: SpotifyAuthUiState = SpotifyAuthUiState(),
    musicPickerState: NoteMusicPickerUiState = NoteMusicPickerUiState(),
    audioState: PreviewPlayerState = PreviewPlayerState(),
    onOpenMusicPicker: () -> Unit = {},
    onSearchSongs: (String) -> Unit = {},
    onPreviewSong: (MusicSearchResult) -> Unit = {},
    onConnectSpotify: (() -> Unit)? = null,
    onToggleSpotifyAutoSync: ((Boolean) -> Unit)? = null,
    onRefreshSpotify: (() -> Unit)? = null,
    onShareNote: (text: String, category: String, author: String, status: PresenceStatus) -> Unit,
    onDismiss: () -> Unit
) {
    val parsedNoteText = remember(initialText) {
        when {
            initialText.contains(" • 🎵 ") -> initialText.substringBefore(" • 🎵 ").trim()
            initialText.startsWith("🎵 ") -> ""
            else -> initialText.trim()
        }
    }
    val parsedSong = remember(initialText) {
        when {
            initialText.contains(" • 🎵 ") -> initialText.substringAfter(" • 🎵 ").removePrefix("🎵 ").trim()
            initialText.startsWith("🎵 ") -> initialText.removePrefix("🎵 ").trim()
            else -> ""
        }
    }

    var noteText by remember(parsedNoteText) { mutableStateOf(parsedNoteText) }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedStatus by remember(currentStatus) { mutableStateOf(currentStatus) }
    var selectedAuthor by remember(authorName) { mutableStateOf(authorName) }
    var attachedSong by remember(parsedSong) { mutableStateOf(parsedSong) }
    var songQuery by remember { mutableStateOf("") }
    var attachedLocation by remember { mutableStateOf("") }
    var activeSheet by remember { mutableStateOf(ComposerSheetMode.MUSIC) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    var showSpotifyHowItWorks by remember { mutableStateOf(false) }

    val hasChanges = noteText.trim() != parsedNoteText ||
        attachedSong.trim() != parsedSong ||
        attachedLocation.isNotBlank()

    val composedPreview = buildString {
        if (noteText.isNotBlank()) append(noteText.trim())
        if (attachedSong.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(attachedSong)
        }
        if (attachedLocation.isNotBlank()) {
            if (isNotEmpty()) append(" • ")
            append(attachedLocation)
        }
    }
    val previewCount = composedPreview.length.coerceAtMost(120)
    val canShare = noteText.isNotBlank() || attachedSong.isNotBlank() || attachedLocation.isNotBlank()

    Dialog(
        onDismissRequest = {
            if (hasChanges) showDiscardConfirm = true else onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("instagram_note_composer"),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Header: close X on left, centered "New note"
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (hasChanges) showDiscardConfirm = true else onDismiss()
                        },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .testTag("note_composer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Text(
                        text = "New note",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // "You're sharing from Spotify. How it works" top banner with easy off switch
                if (spotifyState.isConnected && onToggleSpotifyAutoSync != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (spotifyState.autoStreamSync) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("spotify_sharing_top_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Headphones,
                                contentDescription = null,
                                tint = if (spotifyState.autoStreamSync) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clickable { showSpotifyHowItWorks = true }
                            ) {
                                Text(
                                    text = if (spotifyState.autoStreamSync) {
                                        "You're sharing from Spotify."
                                    } else {
                                        "Spotify sharing is off."
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "How it works",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Switch(
                                checked = spotifyState.autoStreamSync,
                                onCheckedChange = { onToggleSpotifyAutoSync(it) },
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = com.example.ui.theme.CrewTheme.tokens.onPrimary,
                                    checkedTrackColor = com.example.ui.theme.CrewTheme.tokens.primary,
                                    checkedBorderColor = com.example.ui.theme.CrewTheme.tokens.primary,
                                    uncheckedThumbColor = com.example.ui.theme.CrewTheme.tokens.muted,
                                    uncheckedTrackColor = com.example.ui.theme.CrewTheme.tokens.cardAlt,
                                    uncheckedBorderColor = com.example.ui.theme.CrewTheme.tokens.border
                                ),
                                modifier = Modifier.testTag("spotify_top_off_switch")
                            )
                        }
                    }
                }

                // Friendly notice if account isn't allowlisted, isn't Premium, or rate-limited
                val spNotice = spotifyState.statusNote
                if (!spNotice.isNullOrBlank() &&
                    !spNotice.startsWith("Connected as") &&
                    !spNotice.contains("SPOTIFY_CLIENT_ID", ignoreCase = true)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("spotify_friendly_status_note")
                    ) {
                        Text(
                            text = spNotice,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                // Live preview at top: avatar + editable bubble
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        EmojiAvatar(
                            emoji = authorEmoji,
                            colorIndex = 0,
                            size = 34.dp,
                            photoUri = authorPhotoUri
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = when {
                                    attachedSong.isNotBlank() -> Icons.Default.MusicNote
                                    attachedLocation.isNotBlank() -> Icons.Default.LocationOn
                                    else -> Icons.Default.Mood
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (noteText.isEmpty() && attachedSong.isEmpty() && attachedLocation.isEmpty()) {
                                    Text(
                                        text = "Write a thought or pick a song…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = noteText,
                                    onValueChange = { noteText = it.take(120) },
                                    textStyle = TextStyle(
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 18.sp
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    maxLines = 2,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("note_content_input")
                                )
                            }
                        }
                    }
                }

                // Attached tags preview + 0/120 counter directly under preview
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (attachedSong.isNotBlank()) {
                            Surface(
                                onClick = { attachedSong = "" },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = attachedSong,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 170.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove song",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                        if (attachedLocation.isNotBlank()) {
                            Surface(
                                onClick = { attachedLocation = "" },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = attachedLocation,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove place",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "$previewCount/120",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Equal-width labeled chips: Song | Place | Mood
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ComposerTabChip(
                        label = "Song",
                        icon = Icons.Default.MusicNote,
                        selected = activeSheet == ComposerSheetMode.MUSIC,
                        onClick = {
                            activeSheet = ComposerSheetMode.MUSIC
                            onOpenMusicPicker()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_tool_music")
                    )
                    ComposerTabChip(
                        label = "Place",
                        icon = Icons.Default.LocationOn,
                        selected = activeSheet == ComposerSheetMode.TAG_LOCATION,
                        onClick = { activeSheet = ComposerSheetMode.TAG_LOCATION },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_tool_tag")
                    )
                    ComposerTabChip(
                        label = "Mood",
                        icon = Icons.Default.Mood,
                        selected = activeSheet == ComposerSheetMode.STATUS,
                        onClick = { activeSheet = ComposerSheetMode.STATUS },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("note_tool_status")
                    )
                }

                // Free-space scrollable body above keyboard
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    when (activeSheet) {
                        ComposerSheetMode.MUSIC -> {
                            OutlinedTextField(
                                value = songQuery,
                                onValueChange = {
                                    songQuery = it.take(48)
                                    onSearchSongs(songQuery)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Search songs",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = if (songQuery.isNotBlank()) {
                                    {
                                        IconButton(onClick = {
                                            songQuery = ""
                                            onSearchSongs("")
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                                        }
                                    }
                                } else null,
                                placeholder = { Text("Search songs or artists") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("note_song_search_input")
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Section label + Connect Spotify action row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        songQuery.isNotBlank() -> "Results"
                                        spotifyState.isConnected && spotifyState.recentTracks.isNotEmpty() -> "Recently played"
                                        else -> "Crew songs"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                if (spotifyState.isConnected) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "Spotify linked",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (onRefreshSpotify != null) {
                                            IconButton(
                                                onClick = onRefreshSpotify,
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = "Refresh Spotify stream",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                } else if (onConnectSpotify != null) {
                                    Surface(
                                        onClick = onConnectSpotify,
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Podcasts,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "Connect Spotify",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (spotifyState.isConnected && onToggleSpotifyAutoSync != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Share what I'm listening to",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = "Checks Spotify every 20s while app is open",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = spotifyState.autoStreamSync,
                                                onCheckedChange = { onToggleSpotifyAutoSync(it) },
                                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                                    checkedThumbColor = com.example.ui.theme.CrewTheme.tokens.onPrimary,
                                                    checkedTrackColor = com.example.ui.theme.CrewTheme.tokens.primary,
                                                    checkedBorderColor = com.example.ui.theme.CrewTheme.tokens.primary,
                                                    uncheckedThumbColor = com.example.ui.theme.CrewTheme.tokens.muted,
                                                    uncheckedTrackColor = com.example.ui.theme.CrewTheme.tokens.cardAlt,
                                                    uncheckedBorderColor = com.example.ui.theme.CrewTheme.tokens.border
                                                ),
                                                modifier = Modifier.testTag("spotify_auto_stream_toggle")
                                            )
                                        }
                                    }
                                }

                                spotifyState.currentlyPlaying?.let { liveSp ->
                                    val label = "${liveSp.title} — ${liveSp.artist}"
                                    Surface(
                                        onClick = { attachedSong = label.take(64) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("note_spotify_live_pick")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (!liveSp.artworkUrl.isNullOrBlank()) {
                                                CrewAsyncImage(
                                                    model = liveSp.artworkUrl,
                                                    contentDescription = liveSp.title,
                                                    contentScale = ContentScale.Crop,
                                                    aspectRatio = 1f,
                                                    shape = RoundedCornerShape(8.dp),
                                                    showRetryText = false,
                                                    compactFallback = true,
                                                    modifier = Modifier.size(40.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (liveSp.isPlaying) "Playing on Spotify" else "Paused on Spotify",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = liveSp.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = liveSp.artist,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = "Attach",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                val tracksToShow = if (songQuery.isNotBlank()) {
                                    musicPickerState.results
                                } else {
                                    musicPickerState.suggestions
                                }
                                val isBusy = if (songQuery.isNotBlank()) {
                                    musicPickerState.isSearching
                                } else {
                                    musicPickerState.isLoadingSuggestions
                                }

                                if (isBusy) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 16.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Finding songs…",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                } else if (tracksToShow.isNotEmpty()) {
                                    tracksToShow.forEach { track ->
                                        val label = "${track.title} — ${track.artist}"
                                        val selected = attachedSong == label
                                        val previewPlaying = audioState.activeTrackId == "note_${track.id}" &&
                                            (audioState.isPlaying || audioState.isBuffering)
                                        Surface(
                                            onClick = { attachedSong = label.take(64) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primaryContainer
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (!track.artworkUrl.isNullOrBlank()) {
                                                    CrewAsyncImage(
                                                        model = track.artworkUrl,
                                                        contentDescription = track.title,
                                                        contentScale = ContentScale.Crop,
                                                        aspectRatio = 1f,
                                                        shape = RoundedCornerShape(6.dp),
                                                        showRetryText = false,
                                                        compactFallback = true,
                                                        modifier = Modifier.size(40.dp)
                                                    )
                                                } else {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        modifier = Modifier.size(40.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                Icons.Default.MusicNote,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = track.title,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = track.artist,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                IconButton(onClick = { onPreviewSong(track) }) {
                                                    Icon(
                                                        imageVector = if (previewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = if (previewPlaying) "Pause preview" else "Preview 30 seconds",
                                                        tint = if (selected || previewPlaying) {
                                                            MaterialTheme.colorScheme.onPrimaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = if (songQuery.isNotBlank()) {
                                            "No songs matched. Try another title or artist."
                                        } else {
                                            "Search for a song or connect Spotify to stream automatically."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = 16.dp)
                                    )
                                }
                            }
                        }

                        ComposerSheetMode.TAG_LOCATION -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Category",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    NOTE_CATEGORIES.forEach { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = { selectedCategory = cat },
                                            label = { Text(noteCategoryDisplay(cat)) }
                                        )
                                    }
                                }
                                Text(
                                    text = "Place",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                OutlinedTextField(
                                    value = attachedLocation,
                                    onValueChange = { attachedLocation = it.take(40) },
                                    placeholder = { Text("Add a spot (e.g. Library, Cafe)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        ComposerSheetMode.STATUS -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Your mood",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    PresenceStatus.entries.forEach { st ->
                                        FilterChip(
                                            selected = selectedStatus == st,
                                            onClick = { selectedStatus = st },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = statusVectorIcon(st),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            },
                                            label = { Text(st.label) }
                                        )
                                    }
                                }
                            }
                        }

                        ComposerSheetMode.AUDIENCE -> {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Share as",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    members.forEach { m ->
                                        FilterChip(
                                            selected = selectedAuthor == m,
                                            onClick = {
                                                selectedAuthor = m
                                                activeSheet = ComposerSheetMode.MUSIC
                                            },
                                            label = { Text(m) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom bar pinned right above keyboard: "Crew · disappears in 24h" + green Share pill
                androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (members.size > 1) {
                                activeSheet = if (activeSheet == ComposerSheetMode.AUDIENCE) {
                                    ComposerSheetMode.MUSIC
                                } else {
                                    ComposerSheetMode.AUDIENCE
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Crew · disappears in 24h",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (members.size > 1) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose sender",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = {
                            val composed = buildString {
                                if (noteText.isNotBlank()) append(noteText.trim())
                                if (attachedSong.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("🎵 $attachedSong")
                                }
                                if (attachedLocation.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("📍 $attachedLocation")
                                }
                            }
                            if (composed.isNotBlank()) {
                                onShareNote(composed, selectedCategory, selectedAuthor, selectedStatus)
                            }
                        },
                        enabled = canShare,
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("submit_note_button")
                    ) {
                        Text("Share", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard note?") },
            text = { Text("Your draft won't be shared with the crew.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                    modifier = Modifier.testTag("discard_note_confirm")
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep editing")
                }
            }
        )
    }

    if (showSpotifyHowItWorks) {
        AlertDialog(
            onDismissRequest = { showSpotifyHowItWorks = false },
            modifier = Modifier.testTag("spotify_how_it_works_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Headphones,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("How Spotify sharing works") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "• Checks what you're playing every 20 seconds, only while this app is open and the switch is on.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Updates your crew note only when the song changes. Friends see it through the live crew feed — we never poll Spotify for anyone else.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• After 2 minutes stopped, your note dims to \"Last played\" and asks whether to leave a new note or delete it.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Your Spotify login tokens stay encrypted on this device and are never saved to Firebase.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSpotifyHowItWorks = false }) {
                    Text("Got it")
                }
            },
            dismissButton = if (spotifyState.autoStreamSync && onToggleSpotifyAutoSync != null) {
                {
                    TextButton(
                        onClick = {
                            onToggleSpotifyAutoSync(false)
                            showSpotifyHowItWorks = false
                        }
                    ) {
                        Text("Turn off", color = MaterialTheme.colorScheme.error)
                    }
                }
            } else null
        )
    }
}

@Composable
private fun ComposerTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

/**
 * Instagram Notes-style popup when tapping a friend's note bubble:
 * shows their avatar, thought bubble, inline Reply input, and quick emoji reaction buttons.
 */
@Composable
fun FriendNoteReplyDialog(
    friend: CrewMemberPresence,
    avatarPhotoUri: String? = friend.photoUri,
    avatarDefaultChoice: String = "",
    onViewProfile: (() -> Unit)? = null,
    onSendReply: (replyText: String) -> Unit,
    onDismiss: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    val statusAccent = statusAccentColor(friend.status)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("friend_note_reply_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    EmojiAvatar(
                        emoji = friend.emoji,
                        colorIndex = (friend.name.hashCode() and 0x7fffffff) % 6,
                        size = 44.dp,
                        photoUri = avatarPhotoUri,
                        userId = friend.userId,
                        displayName = friend.name,
                        defaultAvatarChoice = avatarDefaultChoice
                    )
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(statusAccent)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = friend.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = statusVectorIcon(friend.status),
                            contentDescription = null,
                            tint = statusAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = friend.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusAccent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (onViewProfile != null) {
                    TextButton(
                        onClick = onViewProfile,
                        modifier = Modifier.testTag("note_reply_view_profile_button")
                    ) {
                        Text(
                            text = "Profile",
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        },
        text = {
            val context = LocalContext.current
            val rawThought = friend.thoughtBubble.ifBlank { friend.status.hint }
            val hasMusic = rawThought.contains("🎵") || friend.status == PresenceStatus.LISTENING
            val musicPart = if (rawThought.contains("🎵")) {
                rawThought.substringAfter("🎵").substringBefore(" •").trim()
            } else ""
            val thoughtOnly = if (rawThought.contains("🎵")) {
                rawThought.substringBefore("🎵").trim().removeSuffix("•").trim()
            } else rawThought

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (hasMusic && musicPart.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SpotifyGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = SpotifyGreen,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Streaming on Spotify",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SpotifyGreen,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = musicPart,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = {
                                    val searchUrl = "https://open.spotify.com/search/${android.net.Uri.encode(musicPart)}"
                                    val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(searchUrl))
                                    runCatching { context.startActivity(intent) }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrewTheme.tokens.statusHomeBg,
                                    contentColor = CrewTheme.tokens.statusHomeText
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Open", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (thoughtOnly.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = thoughtOnly,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Quick emoji reactions that send straight as a note reply
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NOTE_REPLY_QUICK_EMOJIS.forEach { emoji ->
                        Surface(
                            onClick = { onSendReply(emoji) },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it.take(200) },
                    placeholder = { Text("Reply to ${friend.name}...") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (replyText.isNotBlank()) {
                                    onSendReply(replyText.trim())
                                }
                            },
                            enabled = replyText.isNotBlank(),
                            modifier = Modifier.testTag("friend_note_reply_send")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send reply",
                                tint = if (replyText.isNotBlank()) DiscordBlurple else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("friend_note_reply_input")
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
