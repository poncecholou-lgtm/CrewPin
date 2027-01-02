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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.music.MusicSearchResult
import com.example.data.music.PreviewPlayerState
import com.example.data.music.SpotifyArtistItem
import com.example.data.music.SpotifyPlaylistItem
import com.example.ui.CrewShareHelper
import com.example.ui.SpotifyAuthUiState
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.crewCardShadow

private enum class SpotifyLibraryTab(val label: String) {
    RECENT("Recently played"),
    TOP_TRACKS("Top tracks"),
    TOP_ARTISTS("Top artists"),
    LIKED("Liked songs"),
    PLAYLISTS("Playlists")
}

private data class SpotifyRangeOption(val value: String, val label: String)

private val SPOTIFY_TIME_RANGES = listOf(
    SpotifyRangeOption("short_term", "4 weeks"),
    SpotifyRangeOption("medium_term", "6 months"),
    SpotifyRangeOption("long_term", "All time")
)

@Composable
fun SpotifyLibrarySection(
    spotifyState: SpotifyAuthUiState,
    audioState: PreviewPlayerState,
    onConnectSpotify: () -> Unit,
    onRefresh: () -> Unit,
    onSelectTimeRange: (String) -> Unit,
    onPlayTrack: (MusicSearchResult) -> Unit,
    onAddTrackToQueue: (MusicSearchResult) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    fallbackArtworkLookup: (MusicSearchResult) -> String? = { null },
    onResolveMissingArtwork: (MusicSearchResult) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    var selectedTab by rememberSaveable { mutableStateOf(SpotifyLibraryTab.RECENT) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spotify_library_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your Spotify",
                    fontSize = if (tokens.isSunny) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                if (spotifyState.isConnected && spotifyState.displayName.isNotBlank()) {
                    Text(
                        text = spotifyState.displayName,
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (spotifyState.isConnected) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_spotify_library_button")
                ) {
                    if (spotifyState.isLoadingLibrary) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = if (tokens.isSunny) tokens.primary else SpotifyGreen
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Spotify library",
                            tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Disconnected state
        if (!spotifyState.isConnected) {
            SpotifyConnectPromptCard(
                isConfigured = spotifyState.isConfigured,
                isAuthorizing = spotifyState.isAuthorizing,
                onConnectClick = onConnectSpotify,
                onContactDeveloper = { onOpenExternalUrl(CrewShareHelper.DEVELOPER_CONTACT_URL) }
            )
            return@Column
        }

        // Scope upgrade banner for users who connected before library scopes were added
        if (spotifyState.needsReconnectForScopes) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spotify_reconnect_banner"),
                shape = RoundedCornerShape(tokens.cardRadius),
                color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = if (tokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (tokens.isSunny) tokens.accentText else SpotifyGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reconnect to unlock your stats",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Approve access once for recently played, top tracks, artists, liked songs, and playlists.",
                            fontSize = 11.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onConnectSpotify,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("spotify_reconnect_button")
                    ) {
                        Text(
                            text = "Reconnect",
                            color = if (tokens.isSunny) tokens.primary else SpotifyGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Category pills with right-edge fade hint
        Box(modifier = Modifier.fillMaxWidth()) {
            val tabScrollState = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(tabScrollState)
                    .padding(end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpotifyLibraryTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    val bgColor = when {
                        tokens.isSunny && active -> tokens.primary
                        tokens.isSunny -> tokens.cardAlt
                        active -> SpotifyGreen
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val fgColor = when {
                        tokens.isSunny && active -> tokens.onPrimary
                        tokens.isSunny -> tokens.text
                        active -> MaterialTheme.colorScheme.onPrimary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(bgColor)
                            .clickable { selectedTab = tab }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("spotify_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }
            }
            val fadeBg = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow
            if (tabScrollState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(28.dp)
                        .height(48.dp)
                        .background(
                            androidx.compose.ui.graphics.Brush.horizontalGradient(
                                colors = listOf(androidx.compose.ui.graphics.Color.Transparent, fadeBg)
                            )
                        )
                )
            }
        }

        // Time range selector for Top Tracks & Top Artists
        if (selectedTab == SpotifyLibraryTab.TOP_TRACKS || selectedTab == SpotifyLibraryTab.TOP_ARTISTS) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SPOTIFY_TIME_RANGES.forEach { option ->
                    val active = spotifyState.topTimeRange == option.value
                    val bg = when {
                        tokens.isSunny && active -> tokens.softAccent
                        tokens.isSunny -> tokens.card
                        active -> SpotifyGreen.copy(alpha = 0.2f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    }
                    val fg = when {
                        tokens.isSunny && active -> tokens.accentText
                        tokens.isSunny -> tokens.muted
                        active -> SpotifyGreen
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .clickable { onSelectTimeRange(option.value) }
                            .testTag("spotify_range_${option.value}"),
                        shape = RoundedCornerShape(tokens.tileRadius),
                        color = bg,
                        border = if (tokens.isSunny) {
                            BorderStroke(1.dp, if (active) tokens.primary.copy(alpha = 0.35f) else tokens.borderSubtle)
                        } else null
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = fg,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Content card
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens),
            shape = cardShape,
            color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = if (tokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            when {
                spotifyState.isLoadingLibrary && isTabEmpty(selectedTab, spotifyState) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.5.dp,
                            color = if (tokens.isSunny) tokens.primary else SpotifyGreen
                        )
                        Text(
                            text = "Loading ${selectedTab.label.lowercase()}…",
                            fontSize = 13.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                !spotifyState.libraryError.isNullOrBlank() && isTabEmpty(selectedTab, spotifyState) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Spotify library is invite-only",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = spotifyState.libraryError,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Personal library sync requires allowlist access from the owner/developer. Soundtrip 30s previews & YouTube playback work normally without connecting.",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = { onOpenExternalUrl(CrewShareHelper.DEVELOPER_CONTACT_URL) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = "Message developer · Click me",
                                fontSize = 12.sp,
                                color = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = onRefresh,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Try again",
                                    color = if (tokens.isSunny) tokens.primary else SpotifyGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = onConnectSpotify,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Reconnect",
                                    color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                selectedTab == SpotifyLibraryTab.RECENT -> {
                    SpotifyTrackList(
                        tracks = spotifyState.recentTracks,
                        showRank = false,
                        emptyMessage = "No recently played songs yet. Play something on Spotify and tap refresh.",
                        audioState = audioState,
                        onPlayTrack = onPlayTrack,
                        onAddTrackToQueue = onAddTrackToQueue,
                        onOpenExternalUrl = onOpenExternalUrl,
                        fallbackArtworkLookup = fallbackArtworkLookup,
                        onResolveMissingArtwork = onResolveMissingArtwork
                    )
                }

                selectedTab == SpotifyLibraryTab.TOP_TRACKS -> {
                    SpotifyTrackList(
                        tracks = spotifyState.topTracks,
                        showRank = true,
                        emptyMessage = "No top tracks found for this time range yet.",
                        audioState = audioState,
                        onPlayTrack = onPlayTrack,
                        onAddTrackToQueue = onAddTrackToQueue,
                        onOpenExternalUrl = onOpenExternalUrl,
                        fallbackArtworkLookup = fallbackArtworkLookup,
                        onResolveMissingArtwork = onResolveMissingArtwork
                    )
                }

                selectedTab == SpotifyLibraryTab.LIKED -> {
                    SpotifyTrackList(
                        tracks = spotifyState.savedTracks,
                        showRank = false,
                        emptyMessage = "No liked songs found in your Spotify library.",
                        audioState = audioState,
                        onPlayTrack = onPlayTrack,
                        onAddTrackToQueue = onAddTrackToQueue,
                        onOpenExternalUrl = onOpenExternalUrl,
                        fallbackArtworkLookup = fallbackArtworkLookup,
                        onResolveMissingArtwork = onResolveMissingArtwork
                    )
                }

                selectedTab == SpotifyLibraryTab.TOP_ARTISTS -> {
                    SpotifyArtistList(
                        artists = spotifyState.topArtists,
                        emptyMessage = "No top artists found for this time range yet.",
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }

                selectedTab == SpotifyLibraryTab.PLAYLISTS -> {
                    SpotifyPlaylistList(
                        playlists = spotifyState.playlists,
                        emptyMessage = "No Spotify playlists found yet.",
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }
            }
        }

        if (selectedTab == SpotifyLibraryTab.TOP_TRACKS || selectedTab == SpotifyLibraryTab.TOP_ARTISTS) {
            Text(
                text = "Ranked by Spotify listening affinity (exact play counts aren't provided by Spotify).",
                fontSize = 11.sp,
                color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

private fun isTabEmpty(tab: SpotifyLibraryTab, state: SpotifyAuthUiState): Boolean = when (tab) {
    SpotifyLibraryTab.RECENT -> state.recentTracks.isEmpty()
    SpotifyLibraryTab.TOP_TRACKS -> state.topTracks.isEmpty()
    SpotifyLibraryTab.TOP_ARTISTS -> state.topArtists.isEmpty()
    SpotifyLibraryTab.LIKED -> state.savedTracks.isEmpty()
    SpotifyLibraryTab.PLAYLISTS -> state.playlists.isEmpty()
}

@Composable
private fun SpotifyConnectPromptCard(
    isConfigured: Boolean,
    isAuthorizing: Boolean,
    onConnectClick: () -> Unit,
    onContactDeveloper: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val cardShape = RoundedCornerShape(tokens.cardRadius)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .crewCardShadow(cardShape, tokens)
            .testTag("spotify_connect_prompt_card"),
        shape = cardShape,
        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (tokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(tokens.tileRadius))
                        .background(if (tokens.isSunny) tokens.softAccent else SpotifyGreen.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = null,
                        tint = if (tokens.isSunny) tokens.accentText else SpotifyGreen,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Connect Spotify",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "View your top tracks, artists, and playlists. 30s previews & YouTube always work in Soundtrip without login.",
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                onClick = onContactDeveloper,
                shape = RoundedCornerShape(tokens.tileRadius),
                color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Personal library sync requires allowlist access from the owner/developer — click me",
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Message developer",
                        tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Button(
                onClick = onConnectClick,
                enabled = isConfigured && !isAuthorizing,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (tokens.isSunny) tokens.primary else SpotifyGreen,
                    contentColor = if (tokens.isSunny) tokens.onPrimary else MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("spotify_library_connect_button")
            ) {
                if (isAuthorizing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = if (tokens.isSunny) tokens.onPrimary else MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Opening Spotify…", fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = if (isConfigured) "Connect Spotify" else "Spotify isn't configured yet",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyTrackList(
    tracks: List<MusicSearchResult>,
    showRank: Boolean,
    emptyMessage: String,
    audioState: PreviewPlayerState,
    onPlayTrack: (MusicSearchResult) -> Unit,
    onAddTrackToQueue: (MusicSearchResult) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    fallbackArtworkLookup: (MusicSearchResult) -> String? = { null },
    onResolveMissingArtwork: (MusicSearchResult) -> Unit = {}
) {
    val tokens = CrewTheme.tokens
    if (tracks.isEmpty()) {
        EmptySpotifyState(message = emptyMessage)
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        tracks.forEachIndexed { idx, track ->
            val trackKey = "sp_preview_${track.id}"
            val isThisPlaying = audioState.activeTrackId == trackKey && audioState.isPlaying
            val isThisBuffering = audioState.activeTrackId == trackKey && audioState.isBuffering
            val resolvedArtwork = track.artworkUrl?.takeIf { it.isNotBlank() }
                ?: fallbackArtworkLookup(track)?.takeIf { it.isNotBlank() }

            LaunchedEffect(track.id, resolvedArtwork) {
                if (resolvedArtwork.isNullOrBlank()) {
                    onResolveMissingArtwork(track)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(track.openSpotifyUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("spotify_track_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showRank) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    tokens.isSunny && idx < 3 -> tokens.softAccent
                                    tokens.isSunny -> tokens.cardAlt
                                    idx < 3 -> SpotifyGreen.copy(alpha = 0.2f)
                                    else -> MaterialTheme.colorScheme.surfaceContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "#${idx + 1}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                tokens.isSunny && idx < 3 -> tokens.accentText
                                tokens.isSunny -> tokens.muted
                                idx < 3 -> SpotifyGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                val artFallback: @Composable () -> Unit = {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = track.title,
                            tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (!resolvedArtwork.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = resolvedArtwork,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 1f,
                        shape = RoundedCornerShape(tokens.tileRadius),
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.size(44.dp),
                        errorFallback = {
                            LaunchedEffect(track.id) { onResolveMissingArtwork(track) }
                            artFallback()
                        }
                    )
                } else {
                    LaunchedEffect(track.id) { onResolveMissingArtwork(track) }
                    artFallback()
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onPlayTrack(track) },
                    modifier = Modifier.testTag("spotify_play_track_$idx")
                ) {
                    if (isThisBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = if (tokens.isSunny) tokens.primary else SpotifyGreen
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isThisPlaying) {
                                        if (tokens.isSunny) tokens.primary else SpotifyGreen
                                    } else {
                                        if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainer
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isThisPlaying) "Pause ${track.title}" else "Preview ${track.title}",
                                tint = if (isThisPlaying) {
                                    if (tokens.isSunny) tokens.onPrimary else MaterialTheme.colorScheme.onPrimary
                                } else {
                                    if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onAddTrackToQueue(track) },
                    modifier = Modifier.testTag("spotify_queue_track_$idx")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add ${track.title} to queue",
                        tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (idx < tracks.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun SpotifyArtistList(
    artists: List<SpotifyArtistItem>,
    emptyMessage: String,
    onOpenExternalUrl: (String) -> Unit
) {
    val tokens = CrewTheme.tokens
    if (artists.isEmpty()) {
        EmptySpotifyState(message = emptyMessage)
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        artists.forEachIndexed { idx, artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(artist.spotifyUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("spotify_artist_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                tokens.isSunny && idx < 3 -> tokens.softAccent
                                tokens.isSunny -> tokens.cardAlt
                                idx < 3 -> SpotifyGreen.copy(alpha = 0.2f)
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#${idx + 1}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            tokens.isSunny && idx < 3 -> tokens.accentText
                            tokens.isSunny -> tokens.muted
                            idx < 3 -> SpotifyGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                if (!artist.imageUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = artist.imageUrl,
                        contentDescription = artist.name,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 1f,
                        shape = CircleShape,
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.size(44.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (tokens.isSunny) tokens.softAccent else SpotifyGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = if (tokens.isSunny) tokens.accentText else SpotifyGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (artist.genres.isNotEmpty()) {
                        Text(
                            text = artist.genres.joinToString(" · "),
                            fontSize = 11.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open ${artist.name} in Spotify",
                    tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (idx < artists.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun SpotifyPlaylistList(
    playlists: List<SpotifyPlaylistItem>,
    emptyMessage: String,
    onOpenExternalUrl: (String) -> Unit
) {
    val tokens = CrewTheme.tokens
    if (playlists.isEmpty()) {
        EmptySpotifyState(message = emptyMessage)
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        playlists.forEachIndexed { idx, playlist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(playlist.spotifyUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("spotify_playlist_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!playlist.imageUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = playlist.imageUrl,
                        contentDescription = playlist.name,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 1f,
                        shape = RoundedCornerShape(tokens.tileRadius),
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.size(48.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(if (tokens.isSunny) tokens.softAccent else SpotifyGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = if (tokens.isSunny) tokens.accentText else SpotifyGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.name,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subtitle = buildString {
                        append("${playlist.trackCount} songs")
                        if (playlist.ownerName.isNotBlank()) {
                            append(" · ${playlist.ownerName}")
                        }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open ${playlist.name} in Spotify",
                    tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (idx < playlists.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun EmptySpotifyState(message: String) {
    val tokens = CrewTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Album,
            contentDescription = null,
            tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp)
        )
        Text(
            text = message,
            fontSize = 13.sp,
            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
    }
}
