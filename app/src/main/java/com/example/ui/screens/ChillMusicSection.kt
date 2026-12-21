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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.music.MusicSearchResult
import com.example.data.music.PreviewPlayerState
import com.example.ui.ChillMusicUiState
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.crewCardShadow

data class ChillStation(
    val id: String,
    val title: String,
    val subtitle: String,
    val query: String
)

val CHILL_STATIONS = listOf(
    ChillStation("citypop", "City Pop", "Midnight drive", "japanese city pop chill"),
    ChillStation("opm", "OPM Chill", "Relaxed hits", "opm acoustic chill"),
    ChillStation("lofi", "Lo-fi", "Soft grooves", "lofi chill beats"),
    ChillStation("rnb", "Late Night R&B", "Smooth & warm", "chill r&b soul"),
    ChillStation("acoustic", "Acoustic Sunset", "Easy guitar", "acoustic indie chill"),
    ChillStation("study", "Study Rain", "Calm piano", "calm piano ambient study")
)

@Composable
fun ChillMusicSection(
    chillState: ChillMusicUiState,
    audioState: PreviewPlayerState,
    onSelectStation: (ChillStation) -> Unit,
    onPlayTrack: (MusicSearchResult) -> Unit,
    onAddTrackToQueue: (MusicSearchResult) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chill_music_section"),
        verticalArrangement = Arrangement.spacedBy(if (tokens.isSunny) 10.dp else 10.dp)
    ) {
        // Section header
        if (tokens.isSunny) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Chill music",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.text
                )
                if (chillState.tracks.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPlayTrack(chillState.tracks.first()) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                            .testTag("play_chill_mix_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Play mix",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentText
                        )
                    }
                }
            }
        } else {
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
                        imageVector = Icons.Default.Headphones,
                        contentDescription = null,
                        tint = SpotifyGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Chill Music",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Tap any vibe for real playable previews",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (chillState.tracks.isNotEmpty()) {
                    TextButton(
                        onClick = { onPlayTrack(chillState.tracks.first()) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("play_chill_mix_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("Play Mix", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Vibe cards row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CHILL_STATIONS.forEachIndexed { idx, station ->
                val selected = chillState.selectedStationId == station.id
                if (tokens.isSunny) {
                    val vibeStyle = tokens.vibeCardStyleForIndex(idx)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vibeStyle.background,
                        modifier = Modifier
                            .width(108.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectStation(station) }
                            .testTag("chill_station_${station.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = station.title,
                                fontSize = 13.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = vibeStyle.content,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = station.subtitle,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                color = vibeStyle.content.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    val swatch = tokens.chillStationSwatch(idx)
                    val cardBg = if (selected) swatch else MaterialTheme.colorScheme.surfaceContainer
                    val cardBorder = if (selected) SpotifyGreen else MaterialTheme.colorScheme.outlineVariant
                    val titleColor = if (selected) tokens.whiteOnMedia else MaterialTheme.colorScheme.onSurface
                    val subtitleColor = if (selected) tokens.whiteOnMedia.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                    val iconCircleBg = if (selected) SpotifyGreen else swatch

                    Surface(
                        shape = RoundedCornerShape(tokens.tileRadius),
                        color = cardBg,
                        border = BorderStroke(width = if (selected) 1.5.dp else 1.dp, color = cardBorder),
                        modifier = Modifier
                            .width(136.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .clickable { onSelectStation(station) }
                            .testTag("chill_station_${station.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(iconCircleBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = tokens.whiteOnMedia,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = station.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = station.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = subtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Track list
        when {
            chillState.isLoading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = if (tokens.isSunny) tokens.primary else SpotifyGreen
                    )
                    Text(
                        text = "Loading ${CHILL_STATIONS.firstOrNull { it.id == chillState.selectedStationId }?.title ?: "chill"} songs…",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted
                    )
                }
            }
            chillState.errorMessage != null -> {
                Text(
                    text = chillState.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
            }
            chillState.tracks.isNotEmpty() -> {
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            chillState.tracks.take(5).forEachIndexed { idx, track ->
                                val isThisPlaying = audioState.activeTrackId == "chill_${track.id}" &&
                                    (audioState.isPlaying || audioState.isBuffering)
                                val tileStyle = tokens.tileStyleForIndex(idx)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onPlayTrack(track) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (!track.artworkUrl.isNullOrBlank()) {
                                        CrewAsyncImage(
                                            model = track.artworkUrl,
                                            contentDescription = track.title,
                                            contentScale = ContentScale.Crop,
                                            aspectRatio = 1f,
                                            shape = RoundedCornerShape(tokens.tileRadius),
                                            showRetryText = false,
                                            compactFallback = true,
                                            modifier = Modifier.size(40.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(tokens.tileRadius))
                                                .background(tileStyle.background),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CrewIcon(
                                                name = "song",
                                                contentDescription = null,
                                                tint = tileStyle.content,
                                                size = 20.dp
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            fontSize = 13.sp,
                                            lineHeight = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isThisPlaying) tokens.accentText else tokens.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            fontSize = 12.sp,
                                            lineHeight = 15.sp,
                                            color = tokens.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onPlayTrack(track) }
                                                .testTag("chill_play_${track.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.primary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CrewIcon(
                                                    name = if (isThisPlaying) "pause" else "play",
                                                    contentDescription = if (isThisPlaying) "Pause preview" else "Play preview",
                                                    tint = tokens.onPrimary,
                                                    size = 14.dp
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(CircleShape)
                                                .clickable { onAddTrackToQueue(track) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            CrewIcon(
                                                name = "add",
                                                contentDescription = "Add ${track.title} to Soundtrip queue",
                                                tint = tokens.muted,
                                                size = 18.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        chillState.tracks.take(5).forEach { track ->
                            val isThisPlaying = audioState.activeTrackId == "chill_${track.id}" &&
                                (audioState.isPlaying || audioState.isBuffering)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isThisPlaying) SpotifyGreen.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onPlayTrack(track) }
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
                                            modifier = Modifier.size(42.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = SpotifyGreen)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isThisPlaying) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { onPlayTrack(track) },
                                        modifier = Modifier.testTag("chill_play_${track.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isThisPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isThisPlaying) "Pause preview" else "Play preview",
                                            tint = if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onAddTrackToQueue(track) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add ${track.title} to Soundtrip queue",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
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
}

@Composable
fun PersistentMiniPlayerBar(
    title: String,
    artist: String,
    artworkUrl: String?,
    audioState: PreviewPlayerState,
    onTogglePlayPause: () -> Unit,
    onNext: (() -> Unit)?,
    onClose: () -> Unit,
    onOpenSoundtrip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(tokens.cardRadius))
                .clickable { onOpenSoundtrip() }
                .testTag("persistent_mini_player"),
            color = tokens.softAccent,
            shape = RoundedCornerShape(tokens.cardRadius)
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!artworkUrl.isNullOrBlank()) {
                        CrewAsyncImage(
                            model = artworkUrl,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            aspectRatio = 1f,
                            shape = RoundedCornerShape(tokens.tileRadius),
                            showRetryText = false,
                            compactFallback = true,
                            modifier = Modifier.size(40.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(tokens.tileRadius))
                                .background(tokens.card),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(
                                name = "song",
                                contentDescription = null,
                                tint = tokens.accentText,
                                size = 20.dp
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (audioState.isBuffering) "Buffering…" else artist,
                            fontSize = 12.sp,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (audioState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(20.dp),
                            strokeWidth = 2.dp,
                            color = tokens.primary
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                CrewIcon(
                                    name = if (audioState.isPlaying) "pause" else "play",
                                    contentDescription = if (audioState.isPlaying) "Pause" else "Play",
                                    tint = tokens.onPrimary,
                                    size = 16.dp
                                )
                            }
                        }
                    }

                    if (onNext != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onNext),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Next track",
                                tint = tokens.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        CrewIcon(
                            name = "close",
                            contentDescription = "Close mini player",
                            tint = tokens.muted,
                            size = 18.dp
                        )
                    }
                }

                if (audioState.isPlaying || audioState.progress > 0f) {
                    LinearProgressIndicator(
                        progress = { audioState.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = tokens.primary,
                        trackColor = tokens.card
                    )
                }
            }
        }
        return
    }

    // Midnight theme: preserve exact existing mini player bar
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onOpenSoundtrip() }
            .testTag("persistent_mini_player"),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 4.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    CrewAsyncImage(
                        model = artworkUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 1f,
                        shape = RoundedCornerShape(6.dp),
                        showRetryText = false,
                        compactFallback = true,
                        modifier = Modifier.size(40.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(SpotifyGreen.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = SpotifyGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (audioState.isBuffering) "Buffering…" else artist,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (audioState.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(20.dp),
                        strokeWidth = 2.dp,
                        color = SpotifyGreen
                    )
                } else {
                    IconButton(onClick = onTogglePlayPause) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (audioState.isPlaying) "Pause" else "Play"
                        )
                    }
                }

                if (onNext != null) {
                    IconButton(onClick = onNext) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next track"
                        )
                    }
                }

                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close mini player",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (audioState.isPlaying || audioState.progress > 0f) {
                LinearProgressIndicator(
                    progress = { audioState.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = SpotifyGreen,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )
            }
        }
    }
}
