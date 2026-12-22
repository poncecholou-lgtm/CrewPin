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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Subscriptions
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
import com.example.data.music.YouTubePlaylistItem
import com.example.data.music.YouTubeSubscriptionItem
import com.example.data.music.YouTubeVideoItem
import com.example.ui.YouTubeAuthUiState
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.crewCardShadow

private enum class YouTubeLibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    LIKED("Liked videos"),
    SUBS("Subscriptions")
}

@Composable
fun YouTubeLibrarySection(
    youtubeState: YouTubeAuthUiState,
    onConnectYouTube: () -> Unit,
    onRefresh: () -> Unit,
    onAddVideoToQueue: (YouTubeVideoItem) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onDisconnectYouTube: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    var selectedTab by rememberSaveable { mutableStateOf(YouTubeLibraryTab.PLAYLISTS) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("youtube_library_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Your YouTube",
                    fontSize = if (tokens.isSunny) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                if (youtubeState.isConnected && youtubeState.channelTitle.isNotBlank()) {
                    val sub = if (youtubeState.channelHandle.isNotBlank()) {
                        "${youtubeState.channelTitle} · ${youtubeState.channelHandle}"
                    } else youtubeState.channelTitle
                    Text(
                        text = sub,
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (youtubeState.isConnected) {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_youtube_library_button")
                ) {
                    if (youtubeState.isLoadingLibrary) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh YouTube library",
                            tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (!youtubeState.isConnected) {
            val cardShape = RoundedCornerShape(tokens.cardRadius)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .crewCardShadow(cardShape, tokens)
                    .testTag("youtube_connect_prompt_card"),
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
                                .background(
                                    if (tokens.isSunny) tokens.liveCoral.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.errorContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartDisplay,
                                contentDescription = null,
                                tint = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Connect YouTube",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sign in with Google to view your playlists, liked videos, and subscriptions right here.",
                                fontSize = 12.sp,
                                color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (!youtubeState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = youtubeState.errorMessage,
                            fontSize = 12.sp,
                            color = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = onConnectYouTube,
                        enabled = !youtubeState.isAuthorizing,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error,
                            contentColor = if (tokens.isSunny) tokens.onLiveCoral else MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("youtube_library_connect_button")
                    ) {
                        if (youtubeState.isAuthorizing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = if (tokens.isSunny) tokens.onLiveCoral else MaterialTheme.colorScheme.onError
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Signing in…", fontWeight = FontWeight.Bold)
                        } else {
                            Text("Connect YouTube with Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@Column
        }

        // Filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            YouTubeLibraryTab.entries.forEach { tab ->
                val active = selectedTab == tab
                val bgColor = when {
                    tokens.isSunny && active -> tokens.liveCoral
                    tokens.isSunny -> tokens.cardAlt
                    active -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val fgColor = when {
                    tokens.isSunny && active -> tokens.onLiveCoral
                    tokens.isSunny -> tokens.text
                    active -> MaterialTheme.colorScheme.onError
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { selectedTab = tab }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("youtube_tab_${tab.name.lowercase()}"),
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
                youtubeState.isLoadingLibrary && isYouTubeTabEmpty(selectedTab, youtubeState) -> {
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
                            color = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "Loading ${selectedTab.label.lowercase()}…",
                            fontSize = 13.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                !youtubeState.errorMessage.isNullOrBlank() && isYouTubeTabEmpty(selectedTab, youtubeState) -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Couldn't load YouTube data",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = youtubeState.errorMessage,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        youtubeState.actionUrl?.takeIf { it.isNotBlank() }?.let { enableUrl ->
                            Button(
                                onClick = { onOpenExternalUrl(enableUrl) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error,
                                    contentColor = if (tokens.isSunny) tokens.onLiveCoral else MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("youtube_enable_api_button")
                            ) {
                                Text("Open Cloud Console", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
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
                                    color = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            TextButton(
                                onClick = onConnectYouTube,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Reconnect",
                                    color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            TextButton(
                                onClick = onDisconnectYouTube,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "Disconnect",
                                    color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                selectedTab == YouTubeLibraryTab.PLAYLISTS -> {
                    YouTubePlaylistList(
                        playlists = youtubeState.playlists,
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }

                selectedTab == YouTubeLibraryTab.LIKED -> {
                    YouTubeLikedList(
                        videos = youtubeState.likedVideos,
                        onAddVideoToQueue = onAddVideoToQueue,
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }

                selectedTab == YouTubeLibraryTab.SUBS -> {
                    YouTubeSubscriptionList(
                        subs = youtubeState.subscriptions,
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }
            }
        }

        Text(
            text = "Note: YouTube removed Watch History (recently watched) from its public API, so only playlists, liked videos, and subscriptions can be loaded.",
            fontSize = 11.sp,
            lineHeight = 15.sp,
            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

private fun isYouTubeTabEmpty(tab: YouTubeLibraryTab, state: YouTubeAuthUiState): Boolean = when (tab) {
    YouTubeLibraryTab.PLAYLISTS -> state.playlists.isEmpty()
    YouTubeLibraryTab.LIKED -> state.likedVideos.isEmpty()
    YouTubeLibraryTab.SUBS -> state.subscriptions.isEmpty()
}

@Composable
private fun YouTubePlaylistList(
    playlists: List<YouTubePlaylistItem>,
    onOpenExternalUrl: (String) -> Unit
) {
    val tokens = CrewTheme.tokens
    if (playlists.isEmpty()) {
        YouTubeEmptyRow("No playlists found on your YouTube account.")
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        playlists.forEachIndexed { idx, playlist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(playlist.playlistUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("youtube_playlist_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!playlist.thumbnailUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = playlist.thumbnailUrl,
                        contentDescription = playlist.title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 16f / 9f,
                        shape = RoundedCornerShape(tokens.tileRadius),
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.width(68.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(
                                if (tokens.isSunny) tokens.liveCoral.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.errorContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            tint = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = playlist.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${playlist.itemCount} videos",
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open ${playlist.title} in YouTube",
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
private fun YouTubeLikedList(
    videos: List<YouTubeVideoItem>,
    onAddVideoToQueue: (YouTubeVideoItem) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    val tokens = CrewTheme.tokens
    if (videos.isEmpty()) {
        YouTubeEmptyRow("No liked videos found on your YouTube account.")
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        videos.forEachIndexed { idx, video ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(video.videoUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("youtube_liked_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!video.thumbnailUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 16f / 9f,
                        shape = RoundedCornerShape(tokens.tileRadius),
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.width(68.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(
                                if (tokens.isSunny) tokens.liveCoral.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.errorContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = video.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = video.channelTitle,
                        fontSize = 12.sp,
                        color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onAddVideoToQueue(video) },
                    modifier = Modifier.testTag("youtube_queue_video_$idx")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add ${video.title} to queue",
                        tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (idx < videos.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun YouTubeSubscriptionList(
    subs: List<YouTubeSubscriptionItem>,
    onOpenExternalUrl: (String) -> Unit
) {
    val tokens = CrewTheme.tokens
    if (subs.isEmpty()) {
        YouTubeEmptyRow("No subscriptions found on your YouTube account.")
        return
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        subs.forEachIndexed { idx, sub ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenExternalUrl(sub.channelUrl) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("youtube_sub_row_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!sub.thumbnailUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = sub.thumbnailUrl,
                        contentDescription = sub.title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 1f,
                        shape = CircleShape,
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.size(42.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (tokens.isSunny) tokens.liveCoral.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.errorContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Subscriptions,
                            contentDescription = null,
                            tint = if (tokens.isSunny) tokens.liveCoral else MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Text(
                    text = sub.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open ${sub.title} on YouTube",
                    tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (idx < subs.lastIndex) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun YouTubeEmptyRow(message: String) {
    val tokens = CrewTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp, horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.SmartDisplay,
            contentDescription = null,
            tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = message,
            fontSize = 13.sp,
            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
