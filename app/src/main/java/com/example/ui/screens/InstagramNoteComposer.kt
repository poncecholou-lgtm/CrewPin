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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.music.MusicSearchResult
import com.example.data.music.PreviewPlayerState
import com.example.data.prefs.PresenceStatus
import com.example.ui.CrewMemberPresence
import com.example.ui.NoteMusicPickerUiState
import com.example.ui.SpotifyAuthUiState
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SunsetCoral

private val NOTE_REPLY_QUICK_EMOJIS = listOf("😂", "😍", "😭", "🔥", "❤️")

private enum class ComposerSheetMode { NONE, MUSIC, TAG_LOCATION, STATUS, AUDIENCE }

/**
 * Full-screen Instagram Notes-style composer:
 * live floating thought bubble above avatar, circular Music / Location / Mood buttons,
 * Discard confirmation on close with unsaved text, and Share pill at bottom-right.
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
    onShareNote: (text: String, category: String, author: String, status: PresenceStatus) -> Unit,
    onDismiss: () -> Unit
) {
    var noteText by remember(initialText) { mutableStateOf(initialText) }
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedStatus by remember(currentStatus) { mutableStateOf(currentStatus) }
    var selectedAuthor by remember(authorName) { mutableStateOf(authorName) }
    var attachedSong by remember { mutableStateOf("") }
    var songQuery by remember { mutableStateOf("") }
    var attachedLocation by remember { mutableStateOf("") }
    var activeSheet by remember { mutableStateOf(ComposerSheetMode.NONE) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val hasChanges = noteText.trim() != initialText.trim() ||
        attachedSong.isNotBlank() ||
        attachedLocation.isNotBlank()

    val canShare = noteText.isNotBlank() || attachedSong.isNotBlank() || attachedLocation.isNotBlank()
    val statusAccent = statusAccentColor(selectedStatus)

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
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top bar: close X on left, tiny avatar preview on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (hasChanges) showDiscardConfirm = true else onDismiss()
                        },
                        modifier = Modifier.testTag("note_composer_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close note composer",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        Text(
                            text = "New Note",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        EmojiAvatar(
                            emoji = authorEmoji,
                            colorIndex = 0,
                            size = 32.dp,
                            photoUri = authorPhotoUri
                        )
                    }
                }

                // Centered floating bubble + avatar + 3 icon pills
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Attached music / location tags above bubble
                    AnimatedVisibility(visible = attachedSong.isNotBlank() || attachedLocation.isNotBlank()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            if (attachedSong.isNotBlank()) {
                                Surface(
                                    onClick = { attachedSong = "" },
                                    shape = RoundedCornerShape(50),
                                    color = SoftRose.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, SoftRose.copy(alpha = 0.5f)),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = SoftRose,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = attachedSong,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SoftRose,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove song",
                                            tint = SoftRose,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            if (attachedLocation.isNotBlank()) {
                                Surface(
                                    onClick = { attachedLocation = "" },
                                    shape = RoundedCornerShape(50),
                                    color = LavenderPop.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, LavenderPop.copy(alpha = 0.5f)),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = LavenderPop,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = attachedLocation,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderPop,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Remove location",
                                            tint = LavenderPop,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Floating thought bubble text input
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(min = 136.dp, max = 260.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (noteText.isEmpty()) {
                                Text(
                                    text = "Ready\nfor...",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center
                                )
                            }
                            BasicTextField(
                                value = noteText,
                                onValueChange = { noteText = it.take(120) },
                                textStyle = TextStyle(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 4,
                                modifier = Modifier
                                    .widthIn(min = 96.dp, max = 224.dp)
                                    .testTag("note_content_input")
                            )
                        }
                    }

                    // Thought-bubble tail dots overlapping down to avatar
                    Box(
                        modifier = Modifier
                            .offset(x = (-18).dp, y = (-2).dp)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = (-10).dp, y = 2.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Big avatar with live status dot
                    Box(contentAlignment = Alignment.BottomEnd) {
                        EmojiAvatar(
                            emoji = authorEmoji,
                            colorIndex = 0,
                            size = 98.dp,
                            photoUri = authorPhotoUri
                        )
                        Surface(
                            onClick = { activeSheet = ComposerSheetMode.STATUS },
                            shape = CircleShape,
                            color = statusAccent,
                            border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.background),
                            modifier = Modifier
                                .offset(x = (-2).dp, y = (-2).dp)
                                .size(26.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(selectedStatus.emoji, fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "${noteCategoryDisplay(selectedCategory)} • ${selectedStatus.emoji} ${selectedStatus.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Trio of Instagram-style circular tool buttons (Music, Location/Category, Mood)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ComposerToolCircle(
                            icon = Icons.Default.MusicNote,
                            accent = SoftRose,
                            contentDescription = "Attach music",
                            selected = attachedSong.isNotBlank() || activeSheet == ComposerSheetMode.MUSIC,
                            onClick = {
                                if (activeSheet == ComposerSheetMode.MUSIC) {
                                    activeSheet = ComposerSheetMode.NONE
                                } else {
                                    activeSheet = ComposerSheetMode.MUSIC
                                    onOpenMusicPicker()
                                }
                            },
                            modifier = Modifier.testTag("note_tool_music")
                        )
                        ComposerToolCircle(
                            icon = Icons.Default.LocationOn,
                            accent = LavenderPop,
                            contentDescription = "Pick category or location",
                            selected = attachedLocation.isNotBlank() || activeSheet == ComposerSheetMode.TAG_LOCATION,
                            onClick = {
                                activeSheet = if (activeSheet == ComposerSheetMode.TAG_LOCATION) ComposerSheetMode.NONE else ComposerSheetMode.TAG_LOCATION
                            },
                            modifier = Modifier.testTag("note_tool_tag")
                        )
                        ComposerToolCircle(
                            icon = Icons.Default.Mood,
                            accent = MintPulse,
                            contentDescription = "Set active status mood",
                            selected = activeSheet == ComposerSheetMode.STATUS,
                            onClick = {
                                activeSheet = if (activeSheet == ComposerSheetMode.STATUS) ComposerSheetMode.NONE else ComposerSheetMode.STATUS
                            },
                            modifier = Modifier.testTag("note_tool_status")
                        )
                    }

                    // Inline expandable picker panel for Music / Category+Location / Status
                    AnimatedVisibility(visible = activeSheet != ComposerSheetMode.NONE) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 18.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                when (activeSheet) {
                                    ComposerSheetMode.MUSIC -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Pick a song",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (spotifyState.isConnected) {
                                                Text(
                                                    text = "🟢 Spotify Linked",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SpotifyGreen,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            } else if (onConnectSpotify != null) {
                                                TextButton(
                                                    onClick = onConnectSpotify,
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Connect Spotify", color = SpotifyGreen, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }

                                        spotifyState.currentlyPlaying?.let { liveSp ->
                                            val label = "${liveSp.title} — ${liveSp.artist}"
                                            Surface(
                                                onClick = {
                                                    attachedSong = label.take(64)
                                                    activeSheet = ComposerSheetMode.NONE
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = SpotifyGreen.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.55f)),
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
                                                        AsyncImage(
                                                            model = liveSp.artworkUrl,
                                                            contentDescription = liveSp.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier
                                                                .size(40.dp)
                                                                .clip(RoundedCornerShape(8.dp))
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.MusicNote,
                                                            contentDescription = null,
                                                            tint = SpotifyGreen,
                                                            modifier = Modifier.size(28.dp)
                                                        )
                                                    }
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (liveSp.isPlaying) "Listening on Spotify now" else "Paused on Spotify",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = SpotifyGreen,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Text(
                                                            text = liveSp.title,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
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
                                                        color = SpotifyGreen,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = songQuery,
                                            onValueChange = {
                                                songQuery = it.take(48)
                                                onSearchSongs(songQuery)
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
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
                                            placeholder = { Text("Search songs or artists…") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("note_song_search_input")
                                        )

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
                                                    .padding(vertical = 8.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = "Finding songs…",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        } else if (tracksToShow.isNotEmpty()) {
                                            Text(
                                                text = when {
                                                    songQuery.isNotBlank() -> "Search Results"
                                                    spotifyState.isConnected && spotifyState.recentTracks.isNotEmpty() -> "Your Recent Spotify Songs"
                                                    else -> "Trending Songs"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                                    .verticalScroll(rememberScrollState()),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                tracksToShow.forEach { track ->
                                                    val label = "${track.title} — ${track.artist}"
                                                    val selected = attachedSong == label
                                                    val previewPlaying = audioState.activeTrackId == "note_${track.id}" &&
                                                        (audioState.isPlaying || audioState.isBuffering)
                                                    Surface(
                                                        onClick = {
                                                            attachedSong = label.take(64)
                                                            activeSheet = ComposerSheetMode.NONE
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.primaryContainer
                                                        } else {
                                                            MaterialTheme.colorScheme.surfaceContainer
                                                        },
                                                        border = if (selected) {
                                                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                                        } else null,
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                        ) {
                                                            if (!track.artworkUrl.isNullOrBlank()) {
                                                                AsyncImage(
                                                                    model = track.artworkUrl,
                                                                    contentDescription = track.title,
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier
                                                                        .size(38.dp)
                                                                        .clip(RoundedCornerShape(8.dp))
                                                                )
                                                            } else {
                                                                Surface(
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    color = SoftRose.copy(alpha = 0.16f),
                                                                    modifier = Modifier.size(38.dp)
                                                                ) {
                                                                    Box(contentAlignment = Alignment.Center) {
                                                                        Icon(
                                                                            Icons.Default.MusicNote,
                                                                            contentDescription = null,
                                                                            tint = SoftRose,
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
                                                                    maxLines = 1,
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
                                                                    contentDescription = if (previewPlaying) "Pause preview" else "Preview song",
                                                                    tint = MaterialTheme.colorScheme.primary
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        } else if (songQuery.isNotBlank()) {
                                            Text(
                                                text = "No matching tracks found — check your connection or try another search.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    ComposerSheetMode.TAG_LOCATION -> {
                                        Text(
                                            text = "Category & location",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            NOTE_CATEGORIES.forEach { cat ->
                                                FilterChip(
                                                    selected = selectedCategory == cat,
                                                    onClick = { selectedCategory = cat },
                                                    label = { Text(noteCategoryDisplay(cat)) }
                                                )
                                            }
                                        }
                                        OutlinedTextField(
                                            value = attachedLocation,
                                            onValueChange = { attachedLocation = it.take(40) },
                                            placeholder = { Text("Add a spot (e.g. Library, Cafe)") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    ComposerSheetMode.STATUS -> {
                                        Text(
                                            text = "Your active status",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            PresenceStatus.entries.forEach { st ->
                                                FilterChip(
                                                    selected = selectedStatus == st,
                                                    onClick = { selectedStatus = st },
                                                    label = { Text("${st.emoji} ${st.label}") }
                                                )
                                            }
                                        }
                                    }

                                    ComposerSheetMode.AUDIENCE -> {
                                        Text(
                                            text = "Share as",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            members.forEach { m ->
                                                FilterChip(
                                                    selected = selectedAuthor == m,
                                                    onClick = {
                                                        selectedAuthor = m
                                                        activeSheet = ComposerSheetMode.NONE
                                                    },
                                                    label = { Text(m) }
                                                )
                                            }
                                        }
                                    }

                                    ComposerSheetMode.NONE -> Unit
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "${noteText.length}/120",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }

                // Bottom bar: Share with crew selector on left, Share pill button on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (members.size > 1) {
                                activeSheet = if (activeSheet == ComposerSheetMode.AUDIENCE) ComposerSheetMode.NONE else ComposerSheetMode.AUDIENCE
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (members.size > 1) "Crew • as $selectedAuthor" else "Share with crew",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (members.size > 1) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose sender",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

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
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DiscordBlurple,
                            contentColor = Color.White,
                            disabledContainerColor = DiscordBlurple.copy(alpha = 0.35f),
                            disabledContentColor = Color.White.copy(alpha = 0.6f)
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("submit_note_button")
                    ) {
                        Text("Share", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("Discard note?") },
            text = { Text("If you go back now, your note won't be shared with the crew.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                    modifier = Modifier.testTag("discard_note_confirm")
                ) {
                    Text("Discard", color = SunsetCoral, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("Keep editing")
                }
            }
        )
    }
}

@Composable
private fun ComposerToolCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = accent,
                modifier = Modifier.size(22.dp)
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    EmojiAvatar(
                        emoji = friend.emoji,
                        colorIndex = (friend.name.hashCode() and 0x7fffffff) % 6,
                        size = 44.dp,
                        photoUri = friend.photoUri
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
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${friend.status.emoji} ${friend.status.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = friend.thoughtBubble.ifBlank { friend.status.hint },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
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
