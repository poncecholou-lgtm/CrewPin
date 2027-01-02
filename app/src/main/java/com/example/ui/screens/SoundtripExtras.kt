package com.example.ui.screens

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.crewCardShadow
import com.example.data.local.JamTrackEntity
import com.example.ui.components.CrewAsyncImage
import com.example.data.music.ChartHitTrack
import com.example.data.music.MusicLinkMetadata
import com.example.data.music.MusicSearchResult
import com.example.ui.CrewShareHelper
import com.example.ui.YouTubeEmbedUiState
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView
import com.example.data.music.PreviewPlayerState
import com.example.data.prefs.CrewSettings
import com.example.ui.ChartHitsUiState
import com.example.ui.LinkImportUiState
import com.example.ui.LiveStreamUiState
import com.example.ui.MusicSearchUiState
import com.example.ui.SpotifyAuthUiState
import com.example.ui.YouTubeAuthUiState
import com.example.ui.theme.CrewTheme

private val HIT_REGIONS = listOf(
    "us" to "US / Global",
    "ph" to "Philippines",
    "gb" to "UK",
    "kr" to "Korea",
    "jp" to "Japan"
)

private val GENRE_PRESETS = listOf(
    "Pop", "OPM", "R&B", "Hip-Hop", "K-Pop", "Lo-Fi", "Indie", "Rock", "EDM"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveStreamRoomCard(
    nowPlaying: JamTrackEntity?,
    artworkUrl: String? = null,
    liveState: LiveStreamUiState,
    audioState: PreviewPlayerState,
    queueSize: Int,
    onToggleTuneIn: (Boolean) -> Unit,
    onToggleAutoPlay: (Boolean) -> Unit,
    onNextTrack: () -> Unit,
    onGoLiveClick: () -> Unit,
    onToggleAudio: (() -> Unit)? = null,
    onStop: (() -> Unit)? = null,
    onOpenSpotify: (() -> Unit)? = null,
    onOpenYouTube: (() -> Unit)? = null,
    onOpenYtMusic: (() -> Unit)? = null,
    youTubeEmbedState: YouTubeEmbedUiState = YouTubeEmbedUiState(),
    onPlayYouTubeInApp: (() -> Unit)? = null,
    onCloseYouTubeInApp: (() -> Unit)? = null,
    onYouTubeEnded: (() -> Unit)? = null,
    onYouTubeError: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val pulse = rememberInfiniteTransition(label = "live_pulse")
    val dotAlpha = pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750, easing = LinearEasing), RepeatMode.Reverse),
        label = "dot_alpha"
    )
    val eqBar1 = pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "eq1")
    val eqBar2 = pulse.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "eq2")
    val eqBar3 = pulse.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "eq3")

    val isPreviewActive = nowPlaying != null && audioState.activeTrackId == nowPlaying.id
    val isPlayingAudio = isPreviewActive && audioState.isPlaying
    val isBufferingAudio = isPreviewActive && audioState.isBuffering
    val isLiveActive = nowPlaying != null && (liveState.tunedInLive || isPlayingAudio || youTubeEmbedState.isPlaying)
    val canPlayFullYouTube = nowPlaying != null && CrewShareHelper.extractYouTubeVideoId(nowPlaying.linkUrl) != null

    val liveTokens = CrewTheme.tokens
    if (liveTokens.isSunny) {
        val cardShape = RoundedCornerShape(liveTokens.cardRadius)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, liveTokens)
                .testTag("live_stream_room_card"),
            color = liveTokens.card,
            shape = cardShape
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (nowPlaying != null) {
                                Row(
                                    modifier = Modifier.height(12.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    listOf(eqBar1, eqBar2, eqBar3).forEach { h ->
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .height(12.dp)
                                                .graphicsLayer {
                                                    scaleY = h.value
                                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                                }
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(liveTokens.liveCoral)
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(liveTokens.liveCoral.copy(alpha = 0.7f))
                                )
                            }
                            Text(
                                text = if (nowPlaying != null) "LIVE CREW STREAM · NOW PLAYING" else "LIVE CREW STREAM",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = liveTokens.liveCoral
                            )
                        }
                        if (nowPlaying == null) {
                            Text(
                                text = "Tune in live or start streaming what you're listening to",
                                fontSize = 13.sp,
                                lineHeight = 17.sp,
                                color = liveTokens.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "DJ ${liveState.currentStreamerName ?: nowPlaying.addedBy} is spinning for the crew",
                                fontSize = 12.sp,
                                color = liveTokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (liveState.tunedInLive) liveTokens.primary else liveTokens.liveCoral,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(38.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onToggleTuneIn(!liveState.tunedInLive) }
                            .testTag("live_stream_toggle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CrewIcon(
                                name = if (liveState.tunedInLive) "check" else "live",
                                contentDescription = null,
                                tint = liveTokens.onLiveCoral,
                                size = 15.dp
                            )
                            Text(
                                text = if (liveState.tunedInLive) "Tuned in" else "Live",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = liveTokens.onLiveCoral,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (nowPlaying != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(liveTokens.tileRadius))
                                .background(liveTokens.softAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!artworkUrl.isNullOrBlank()) {
                                CrewAsyncImage(
                                    model = artworkUrl,
                                    contentDescription = "${nowPlaying.title} album art",
                                    contentScale = ContentScale.Crop,
                                    aspectRatio = 1f,
                                    shape = RoundedCornerShape(liveTokens.tileRadius),
                                    showRetryText = false,
                                    compactFallback = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                CrewIcon(
                                    name = "song",
                                    contentDescription = null,
                                    tint = liveTokens.accentText,
                                    size = 24.dp
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = nowPlaying.title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = liveTokens.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = nowPlaying.artist.ifBlank { "Unknown Artist" },
                                fontSize = 12.sp,
                                color = liveTokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    AnimatedVisibility(visible = isPreviewActive) {
                        LinearProgressIndicator(
                            progress = { if (isBufferingAudio) 0.2f else audioState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape),
                            color = liveTokens.primary,
                            trackColor = liveTokens.softAccent
                        )
                    }

                    AnimatedVisibility(visible = youTubeEmbedState.isVisible && !youTubeEmbedState.videoId.isNullOrBlank()) {
                        CrewYouTubePlayerStage(
                            videoId = youTubeEmbedState.videoId.orEmpty(),
                            title = youTubeEmbedState.title.ifBlank { nowPlaying.title },
                            errorMessage = youTubeEmbedState.errorMessage,
                            onClose = { onCloseYouTubeInApp?.invoke() },
                            onOpenExternal = { onOpenYouTube?.invoke() },
                            onEnded = { onYouTubeEnded?.invoke() },
                            onError = { msg -> onYouTubeError?.invoke(msg) }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (canPlayFullYouTube && onPlayYouTubeInApp != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = liveTokens.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onPlayYouTubeInApp)
                                    .testTag("live_play_youtube_inapp_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    CrewIcon(name = "play", contentDescription = "Play full track", tint = liveTokens.whiteOnMedia, size = 14.dp)
                                    Text(
                                        text = if (youTubeEmbedState.isVisible && youTubeEmbedState.trackId == nowPlaying.id) "Playing" else "Play full",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = liveTokens.whiteOnMedia
                                    )
                                }
                            }
                        }
                        if (onToggleAudio != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = liveTokens.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onToggleAudio)
                                    .testTag("live_play_preview_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isBufferingAudio) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = liveTokens.onPrimary
                                        )
                                    } else {
                                        CrewIcon(
                                            name = if (isPlayingAudio) "pause" else "play",
                                            contentDescription = if (isPlayingAudio) "Pause 30 second preview" else "Play 30 second preview",
                                            tint = liveTokens.onPrimary,
                                            size = 14.dp
                                        )
                                    }
                                    Text(
                                        text = if (isPlayingAudio) "Pause 30s" else "Play 30s",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = liveTokens.onPrimary
                                    )
                                }
                            }
                        }
                        if (onOpenSpotify != null || onOpenYouTube != null || onOpenYtMusic != null) {
                            OpenInPlatformMenuButton(
                                onOpenSpotify = onOpenSpotify,
                                onOpenYouTube = onOpenYouTube,
                                onOpenYtMusic = onOpenYtMusic,
                                testTag = "live_open_in_menu_button"
                            )
                        }
                        if (onStop != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = liveTokens.card,
                                border = BorderStroke(1.dp, liveTokens.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable(onClick = onStop)
                                    .testTag("live_stop_button")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = liveTokens.liveCoral)
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = liveTokens.border)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = liveTokens.softAccent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onGoLiveClick() }
                            .testTag("go_live_listening_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CrewIcon(name = "listening", contentDescription = null, tint = liveTokens.accentText, size = 14.dp)
                            Text(
                                text = "Go live",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = liveTokens.accentText
                            )
                        }
                    }
                    if (queueSize > 1) {
                        IconButton(
                            onClick = onNextTrack,
                            modifier = Modifier.testTag("live_next_track_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Skip to next song in live stream",
                                tint = liveTokens.accentText
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Auto-play",
                        fontSize = 12.sp,
                        color = liveTokens.muted
                    )
                    Switch(
                        checked = liveState.autoPlayQueue,
                        onCheckedChange = onToggleAutoPlay
                    )
                }
            }
        }
        return
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_stream_room_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            if (nowPlaying != null) 1.5.dp else 1.dp,
            if (nowPlaying != null) {
                Brush.horizontalGradient(listOf(liveTokens.primary, liveTokens.softAccent, liveTokens.primary))
            } else {
                Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
            }
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (nowPlaying != null) {
                        Row(
                            modifier = Modifier.height(14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(eqBar1, eqBar2, eqBar3).forEach { h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(14.dp)
                                                .graphicsLayer {
                                                    scaleY = h.value
                                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                                }
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(liveTokens.primary)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .graphicsLayer { alpha = if (isLiveActive) dotAlpha.value else 1f }
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                    }
                    Column {
                        Text(
                            text = if (nowPlaying != null) "LIVE CREW STREAM · NOW PLAYING" else "LIVE CREW STREAM",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (nowPlaying != null) liveTokens.accentText else liveTokens.muted
                        )
                        Text(
                            text = if (nowPlaying != null) {
                                "DJ ${liveState.currentStreamerName ?: nowPlaying.addedBy} is spinning live"
                            } else {
                                "Broadcast what you're listening to or tune in live with your crew"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (queueSize > 1) {
                    IconButton(
                        onClick = onNextTrack,
                        modifier = Modifier.testTag("live_next_track_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Skip to next song in live stream",
                            tint = liveTokens.accentText
                        )
                    }
                }
            }

            if (nowPlaying != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(listOf(liveTokens.softAccent, liveTokens.cardAlt))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            CrewAsyncImage(
                                model = artworkUrl,
                                contentDescription = "${nowPlaying.title} album art",
                                contentScale = ContentScale.Crop,
                                aspectRatio = 1f,
                                shape = RoundedCornerShape(14.dp),
                                showRetryText = false,
                                compactFallback = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = liveTokens.accentText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            nowPlaying.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = nowPlaying.artist.ifBlank { "Unknown" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AnimatedVisibility(visible = isPreviewActive) {
                    LinearProgressIndicator(
                        progress = { if (isBufferingAudio) 0.2f else audioState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = liveTokens.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                AnimatedVisibility(visible = youTubeEmbedState.isVisible && !youTubeEmbedState.videoId.isNullOrBlank()) {
                    CrewYouTubePlayerStage(
                        videoId = youTubeEmbedState.videoId.orEmpty(),
                        title = youTubeEmbedState.title.ifBlank { nowPlaying.title },
                        errorMessage = youTubeEmbedState.errorMessage,
                        onClose = { onCloseYouTubeInApp?.invoke() },
                        onOpenExternal = { onOpenYouTube?.invoke() },
                        onEnded = { onYouTubeEnded?.invoke() },
                        onError = { msg -> onYouTubeError?.invoke(msg) }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canPlayFullYouTube && onPlayYouTubeInApp != null) {
                        Button(
                            onClick = onPlayYouTubeInApp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = liveTokens.primary,
                                contentColor = liveTokens.onPrimary
                            ),
                            modifier = Modifier.testTag("live_play_youtube_inapp_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Play full track", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (youTubeEmbedState.isVisible && youTubeEmbedState.trackId == nowPlaying.id) "Playing" else "Play full")
                        }
                    }
                    if (onToggleAudio != null) {
                        Button(
                            onClick = onToggleAudio,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = liveTokens.primary,
                                contentColor = liveTokens.onPrimary
                            ),
                            modifier = Modifier.testTag("live_play_preview_button")
                        ) {
                            if (isBufferingAudio) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = liveTokens.onAmberDark
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingAudio) "Pause 30 second preview" else "Play 30 second preview",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (isPlayingAudio) "Pause 30s" else "Play 30s")
                        }
                    }
                    if (onOpenSpotify != null || onOpenYouTube != null || onOpenYtMusic != null) {
                        OpenInPlatformMenuButton(
                            onOpenSpotify = onOpenSpotify,
                            onOpenYouTube = onOpenYouTube,
                            onOpenYtMusic = onOpenYtMusic,
                            testTag = "live_open_in_menu_button"
                        )
                    }
                    if (onStop != null) {
                        OutlinedButton(
                            onClick = onStop,
                            modifier = Modifier.testTag("live_stop_button")
                        ) {
                            Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onToggleTuneIn(!liveState.tunedInLive) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (liveState.tunedInLive) liveTokens.primary else liveTokens.liveCoral,
                        contentColor = if (liveState.tunedInLive) liveTokens.onPrimary else liveTokens.onLiveCoral
                    ),
                    modifier = Modifier.testTag("live_stream_toggle_button")
                ) {
                    Icon(
                        imageVector = if (liveState.tunedInLive) Icons.Default.CheckCircle else Icons.Default.Podcasts,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (liveState.tunedInLive) "Tuned In Live" else "Tune In Live")
                }

                FilledTonalButton(
                    onClick = onGoLiveClick,
                    modifier = Modifier.testTag("go_live_listening_button")
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Go Live: Listening To")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Continuous auto-play next song in queue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = liveState.autoPlayQueue,
                    onCheckedChange = onToggleAutoPlay
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoLiveListeningDialog(
    signatureAnthem: String,
    searchState: MusicSearchUiState,
    onSearch: (String) -> Unit,
    onBroadcastSong: (title: String, artist: String, mood: String, linkUrl: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Live Vibe") }
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Stream What You're Listening To") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pick or type the song you're playing right now — your whole crew will see & hear it sync live!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (signatureAnthem.isNotBlank()) {
                    FilledTonalButton(
                        onClick = {
                            val parts = signatureAnthem.split(" - ", limit = 2)
                            val anthemTitle = parts[0].trim()
                            val anthemArtist = parts.getOrElse(1) { "" }.trim()
                            onBroadcastSong(anthemTitle, anthemArtist, "On Repeat", "")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Podcasts, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Go Live with On Repeat: $signatureAnthem", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Search real song to stream") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = { onSearch(query) },
                        enabled = query.isNotBlank() && !searchState.isSearching
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search song")
                    }
                }

                if (searchState.isSearching) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                }

                searchState.results.take(4).forEach { res: MusicSearchResult ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onBroadcastSong(res.title, res.artist, mood, res.spotifySearchUrl)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Podcasts, contentDescription = null, tint = CrewTheme.tokens.accentText, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(res.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(res.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Text("Go Live", style = MaterialTheme.typography.labelMedium, color = CrewTheme.tokens.accentText, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider()

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Or enter Song Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = artist,
                    onValueChange = { artist = it },
                    label = { Text("Artist (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Live Vibe", "Chill", "Hype", "Roadtrip", "Late Night").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onBroadcastSong(title, artist, mood, "") },
                enabled = title.isNotBlank()
            ) {
                Text("Start Live Stream")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun MusicTasteAndConnectCard(
    settings: CrewSettings,
    spotifyState: SpotifyAuthUiState = SpotifyAuthUiState(),
    onEditConnectClick: () -> Unit,
    onShareTasteInApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
                .testTag("music_taste_card"),
            color = tokens.card,
            shape = cardShape
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(tokens.softAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        CrewIcon(name = "song", contentDescription = null, tint = tokens.accentText, size = 18.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your music taste",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Vibes, top artists & linked apps",
                            fontSize = 12.sp,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onEditConnectClick)
                            .testTag("connect_music_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CrewIcon(name = "invite-link", contentDescription = null, tint = tokens.text, size = 14.dp)
                            Text(
                                text = "Edit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.text
                            )
                        }
                    }
                }

                spotifyState.currentlyPlaying?.let { liveSp ->
                    if (liveSp.isPlaying) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tokens.noteMint.background,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CrewIcon(name = "listening", contentDescription = null, tint = tokens.noteMint.text, size = 16.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Streaming on Spotify · Auto-synced",
                                        fontSize = 11.sp,
                                        color = tokens.noteMint.text,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${liveSp.title} — ${liveSp.artist}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                if (settings.favoriteGenres.isNotBlank() || settings.favoriteArtists.isNotBlank() || settings.signatureAnthem.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (settings.favoriteGenres.isNotBlank()) {
                            Text(
                                text = "Vibes: ${settings.favoriteGenres}",
                                fontSize = 12.sp,
                                color = tokens.muted
                            )
                        }
                        if (settings.favoriteArtists.isNotBlank()) {
                            Text(
                                text = "Top artists: ${settings.favoriteArtists}",
                                fontSize = 12.sp,
                                color = tokens.muted
                            )
                        }
                        if (settings.signatureAnthem.isNotBlank()) {
                            Text(
                                text = "On repeat: ${settings.signatureAnthem}",
                                fontSize = 12.sp,
                                color = tokens.accentText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = tokens.softAccent,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onShareTasteInApp)
                        .testTag("share_taste_chat_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        CrewIcon(name = "nav-chat", contentDescription = null, tint = tokens.accentText, size = 14.dp)
                        Text("Post taste in chat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
                    }
                }
            }
        }
        return
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("music_taste_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(
                    tokens.primary.copy(alpha = 0.45f),
                    tokens.softAccent,
                    tokens.primary.copy(alpha = 0.45f)
                )
            )
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${settings.myEmoji} Your Music Taste",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Vibes, top artists & linked apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onEditConnectClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("connect_music_button")
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit")
                }
            }

            spotifyState.currentlyPlaying?.let { liveSp ->
                if (liveSp.isPlaying) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.softAccent,
                        border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = tokens.accentText,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Streaming on Spotify · Auto-synced to Note",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${liveSp.title} — ${liveSp.artist}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (settings.favoriteGenres.isNotBlank()) {
                    Text(
                        text = "🎵 Vibes: ${settings.favoriteGenres}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (settings.favoriteArtists.isNotBlank()) {
                    Text(
                        text = "⭐ Top Artists: ${settings.favoriteArtists}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (settings.signatureAnthem.isNotBlank()) {
                    Text(
                        text = "🔥 On Repeat: ${settings.signatureAnthem}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.accentText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FilledTonalButton(
                onClick = onShareTasteInApp,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = tokens.softAccent,
                    contentColor = tokens.accentText
                ),
                modifier = Modifier.testTag("share_taste_chat_button")
            ) {
                Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Post Taste in Crew Chat")
            }
        }
    }
}

@Composable
fun OpenInPlatformMenuButton(
    onOpenSpotify: (() -> Unit)? = null,
    onOpenYouTube: (() -> Unit)? = null,
    onOpenYtMusic: (() -> Unit)? = null,
    label: String = "Open in",
    testTag: String? = null,
    spotifyLabel: String = "Spotify",
    youtubeLabel: String = "YouTube",
    ytMusicLabel: String = "YT Music"
) {
    val tokens = CrewTheme.tokens
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(18.dp),
            color = if (tokens.isSunny) tokens.cardAlt else MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Choose platform",
                    tint = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            if (onOpenSpotify != null) {
                DropdownMenuItem(
                    text = { Text(spotifyLabel) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        expanded = false
                        onOpenSpotify()
                    }
                )
            }
            if (onOpenYouTube != null) {
                DropdownMenuItem(
                    text = { Text(youtubeLabel) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        expanded = false
                        onOpenYouTube()
                    }
                )
            }
            if (onOpenYtMusic != null) {
                DropdownMenuItem(
                    text = { Text(ytMusicLabel) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    onClick = {
                        expanded = false
                        onOpenYtMusic()
                    }
                )
            }
        }
    }
}

@Composable
fun SongHitsSectionCard(
    chartState: ChartHitsUiState,
    audioState: PreviewPlayerState,
    onSelectRegion: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpenSpotifyCharts: () -> Unit,
    onOpenYouTubeCharts: () -> Unit,
    onTogglePreview: (ChartHitTrack) -> Unit,
    onQueueHit: (ChartHitTrack) -> Unit,
    onOpenSpotify: (ChartHitTrack) -> Unit,
    onOpenYouTube: (ChartHitTrack) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    var expandedAll by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("song_hits_card"),
        colors = CardDefaults.cardColors(containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, if (tokens.isSunny) tokens.borderSubtle else tokens.border),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Whatshot, contentDescription = null, tint = tokens.accentText)
                    Column {
                        Text(
                            text = "Trending Song Hits",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live top songs with previews and quick links",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh trending song hits")
                }
            }

            // Quick open official Spotify & YouTube Charts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onOpenSpotifyCharts,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.softAccent,
                        contentColor = tokens.accentText
                    )
                ) {
                    Text("Spotify Top 50", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                }
                FilledTonalButton(
                    onClick = onOpenYouTubeCharts,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tokens.cardAlt,
                        contentColor = tokens.text
                    )
                ) {
                    Text("YouTube Top Charts", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }

            // Region selector chips with right-edge fade hint
            Box(modifier = Modifier.fillMaxWidth()) {
                val regionScroll = rememberScrollState()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(regionScroll)
                        .padding(end = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HIT_REGIONS.forEach { (code, label) ->
                        CrewChip(
                            label = label,
                            selected = chartState.regionCode == code,
                            onClick = { onSelectRegion(code) }
                        )
                    }
                }
                if (regionScroll.canScrollForward) {
                    val fadeBg = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .width(28.dp)
                            .height(48.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(androidx.compose.ui.graphics.Color.Transparent, fadeBg)
                                )
                            )
                    )
                }
            }

            when {
                chartState.isLoading && chartState.hits.isEmpty() -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Loading today's hits…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                !chartState.errorMessage.isNullOrBlank() && chartState.hits.isEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = chartState.errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(onClick = onRefresh) {
                            Text("Try Again")
                        }
                    }
                }

                chartState.hits.isNotEmpty() -> {
                    val visibleHits = if (expandedAll) chartState.hits else chartState.hits.take(5)
                    visibleHits.forEachIndexed { index, hit ->
                        val isPlaying = audioState.activeTrackId == "hit_${hit.track.id}" && audioState.isPlaying
                        val isBuffering = audioState.activeTrackId == "hit_${hit.track.id}" && audioState.isBuffering
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                        val hasPreview = !hit.track.previewUrl.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "#${hit.rank}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (hit.rank <= 3) tokens.accentText else tokens.muted,
                                modifier = Modifier.width(28.dp)
                            )
                            val hitArtFallback: @Composable () -> Unit = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.softAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = tokens.accentText)
                                }
                            }
                            if (!hit.track.artworkUrl.isNullOrBlank()) {
                                CrewAsyncImage(
                                    model = hit.track.artworkUrl,
                                    contentDescription = "${hit.track.title} cover",
                                    contentScale = ContentScale.Crop,
                                    aspectRatio = 1f,
                                    shape = RoundedCornerShape(8.dp),
                                    showRetryText = false,
                                    compactFallback = true,
                                    modifier = Modifier.size(44.dp),
                                    errorFallback = hitArtFallback
                                )
                            } else {
                                hitArtFallback()
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = hit.track.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = hit.track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onTogglePreview(hit) },
                                enabled = hasPreview
                            ) {
                                if (isBuffering) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayCircle,
                                        contentDescription = if (hasPreview) "Preview ${hit.track.title}" else "No 30s preview available",
                                        tint = if (hasPreview) tokens.primary else tokens.muted.copy(alpha = 0.45f)
                                    )
                                }
                            }
                            IconButton(onClick = { onQueueHit(hit) }) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add ${hit.track.title} to Soundtrip",
                                    tint = tokens.accentText
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 38.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OpenInPlatformMenuButton(
                                onOpenSpotify = { onOpenSpotify(hit) },
                                onOpenYouTube = { onOpenYouTube(hit) }
                            )
                            if (!hasPreview) {
                                Text(
                                    text = "No preview",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.muted
                                )
                            }
                        }
                    }

                    if (chartState.hits.size > 5) {
                        TextButton(
                            onClick = { expandedAll = !expandedAll },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(if (expandedAll) "Show Top 5" else "Show All Top ${chartState.hits.size} Hits")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConnectMusicAccountsDialog(
    currentSettings: CrewSettings,
    currentUserEmail: String?,
    spotifyState: SpotifyAuthUiState = SpotifyAuthUiState(),
    youtubeState: YouTubeAuthUiState = YouTubeAuthUiState(),
    onConnectSpotifyOAuth: (() -> Unit)? = null,
    onDisconnectSpotify: (() -> Unit)? = null,
    onToggleAutoStreamSync: ((Boolean) -> Unit)? = null,
    onConnectYouTubeOAuth: (() -> Unit)? = null,
    onDisconnectYouTube: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (spotify: String, youtube: String, genres: String, artists: String, anthem: String) -> Unit
) {
    val context = LocalContext.current
    val spotify = spotifyState.profileUrl.ifBlank { currentSettings.spotifyAccount }
    val youtube = youtubeState.channelUrl.ifBlank { currentSettings.youtubeAccount }
    var selectedGenres by remember(currentSettings.favoriteGenres) {
        mutableStateOf(
            currentSettings.favoriteGenres
                .split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()
        )
    }
    var artists by remember(currentSettings.favoriteArtists) { mutableStateOf(currentSettings.favoriteArtists) }
    var anthem by remember(currentSettings.signatureAnthem) { mutableStateOf(currentSettings.signatureAnthem) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Connect Spotify & YouTube") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Link your Spotify & YouTube profiles to stream real music and share your music taste with the crew.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (spotifyState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrewTheme.tokens.softAccent,
                        border = BorderStroke(1.dp, CrewTheme.tokens.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Connected to Spotify",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CrewTheme.tokens.accentText
                                    )
                                    Text(
                                        text = spotifyState.displayName.ifBlank { "Spotify Listener" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (onDisconnectSpotify != null) {
                                    OutlinedButton(
                                        onClick = onDisconnectSpotify,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Disconnect", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-stream to Note & Soundtrip",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Plays sync live to your note bubble",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = spotifyState.autoStreamSync,
                                    onCheckedChange = { onToggleAutoStreamSync?.invoke(it) }
                                )
                            }
                        }
                    }
                }

                // Connected to YouTube card
                if (youtubeState.isConnected) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrewTheme.tokens.softAccent,
                        border = BorderStroke(1.dp, CrewTheme.tokens.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Connected to YouTube",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = CrewTheme.tokens.accentText
                                )
                                Text(
                                    text = youtubeState.channelTitle.ifBlank { "YouTube Account" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (youtubeState.connectedAccountEmail.isNotBlank()) {
                                    Text(
                                        text = youtubeState.connectedAccountEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (onDisconnectYouTube != null) {
                                OutlinedButton(
                                    onClick = onDisconnectYouTube,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text("Disconnect", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                // Full-width real OAuth buttons (no truncation!)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (onConnectSpotifyOAuth != null) {
                                onConnectSpotifyOAuth()
                            }
                        },
                        enabled = onConnectSpotifyOAuth != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrewTheme.tokens.statusHomeBg,
                            contentColor = CrewTheme.tokens.statusHomeText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("connect_spotify_web_button")
                    ) {
                        Text(
                            text = if (spotifyState.isConnected) "Reconnect Spotify" else "Connect Spotify",
                            maxLines = 1
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CrewTheme.tokens.softAccent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Spotify is invite-only during Development Mode. Ask the CrewPin owner to add your Spotify email under Users & Access (limit: 5 users) before connecting.",
                            style = MaterialTheme.typography.labelSmall,
                            color = CrewTheme.tokens.accentText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            if (onConnectYouTubeOAuth != null) {
                                onConnectYouTubeOAuth()
                            }
                        },
                        enabled = onConnectYouTubeOAuth != null && !youtubeState.isAuthorizing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("connect_youtube_web_button")
                    ) {
                        Text(
                            text = when {
                                youtubeState.isAuthorizing -> "Opening Google sign-in…"
                                youtubeState.isConnected -> "Switch Google account"
                                else -> "Connect YouTube · Choose account"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!youtubeState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = youtubeState.errorMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }

                Text("Favorite Vibes / Genres", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GENRE_PRESETS.forEach { genre ->
                        val active = genre in selectedGenres
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedGenres = if (active) selectedGenres - genre else selectedGenres + genre
                            },
                            label = { Text(genre) }
                        )
                    }
                }

                OutlinedTextField(
                    value = artists,
                    onValueChange = { artists = it },
                    label = { Text("Top Artists") },
                    placeholder = { Text("e.g. SZA, Ben&Ben, The Weeknd") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = anthem,
                    onValueChange = { anthem = it },
                    label = { Text("Signature Song On Repeat") },
                    placeholder = { Text("e.g. Good Days - SZA") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val genreText = selectedGenres.joinToString(", ")
                    onSave(spotify, youtube, genreText, artists, anthem)
                }
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadSongDialog(
    members: List<String>,
    importState: LinkImportUiState,
    onLookupLink: (String) -> Unit,
    onClearLink: () -> Unit,
    onUploadFromLink: (meta: MusicLinkMetadata, title: String, artist: String, mood: String, addedBy: String) -> Unit,
    onUploadAudioFile: (title: String, artist: String, localUri: String, mood: String, addedBy: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var artistInput by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Chill") }
    var addedBy by remember { mutableStateOf(members.firstOrNull() ?: "You") }
    var pickedFileUri by remember { mutableStateOf<String?>(null) }
    var pickedFileName by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val extracted = extractAudioMetadata(context, uri)
            pickedFileUri = uri.toString()
            pickedFileName = extracted.fileName
            titleInput = extracted.title
            artistInput = extracted.artist
            onClearLink()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Upload Song to Soundtrip") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Import any Spotify / YouTube song link or upload an audio file from your phone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Option A: Spotify / YouTube Link
                Text("1. From Spotify or YouTube Link", style = MaterialTheme.typography.labelLarge, color = CrewTheme.tokens.accentText)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Paste Spotify / YouTube URL") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("upload_link_input")
                    )
                    FilledTonalButton(
                        onClick = { onLookupLink(urlInput) },
                        enabled = urlInput.isNotBlank() && !importState.isLoading
                    ) {
                        Text("Fetch")
                    }
                }

                if (importState.isLoading) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Reading song details…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                importState.errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                importState.imported?.let { meta ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CrewTheme.tokens.softAccent,
                        border = BorderStroke(1.dp, CrewTheme.tokens.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!meta.thumbnailUrl.isNullOrBlank()) {
                                CrewAsyncImage(
                                    model = meta.thumbnailUrl,
                                    contentDescription = meta.title,
                                    contentScale = ContentScale.Crop,
                                    aspectRatio = 1f,
                                    shape = RoundedCornerShape(8.dp),
                                    showRetryText = false,
                                    compactFallback = true,
                                    modifier = Modifier.size(44.dp)
                                )
                            } else {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = CrewTheme.tokens.accentText)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(meta.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${meta.artist} • ${meta.platform}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Option B: Device Audio File Picker (zero-permission SAF)
                Text("2. Upload Audio File from Device", style = MaterialTheme.typography.labelLarge, color = CrewTheme.tokens.accentText)
                OutlinedButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_audio_file_button")
                ) {
                    Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pickedFileName != null) "Selected: $pickedFileName" else "Choose MP3 / M4A / Audio File")
                }

                AnimatedVisibility(visible = pickedFileUri != null || importState.imported != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = titleInput.ifBlank { importState.imported?.title.orEmpty() },
                            onValueChange = { titleInput = it },
                            label = { Text("Song Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = artistInput.ifBlank { importState.imported?.artist.orEmpty() },
                            onValueChange = { artistInput = it },
                            label = { Text("Artist") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                if (pickedFileUri != null) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, tint = CrewTheme.tokens.accentText, modifier = Modifier.size(16.dp))
                        Text("Ready to play right inside CrewPin!", style = MaterialTheme.typography.labelSmall, color = CrewTheme.tokens.accentText)
                    }
                }

                Text("Vibe", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Chill", "Hype", "Roadtrip", "Late Night", "Throwback").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }

                Text("Uploaded by", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { p ->
                        FilterChip(selected = addedBy == p, onClick = { addedBy = p }, label = { Text(p) })
                    }
                }
            }
        },
        confirmButton = {
            val imported = importState.imported
            val canUploadFile = !pickedFileUri.isNullOrBlank() && titleInput.isNotBlank()
            val canUploadLink = imported != null
            Button(
                onClick = {
                    val uri = pickedFileUri
                    if (canUploadFile && uri != null) {
                        onUploadAudioFile(titleInput, artistInput, uri, mood, addedBy)
                    } else if (imported != null) {
                        val finalTitle = titleInput.trim().ifBlank { imported.title }
                        val finalArtist = artistInput.trim().ifBlank { imported.artist }
                        onUploadFromLink(imported, finalTitle, finalArtist, mood, addedBy)
                    }
                },
                enabled = canUploadFile || canUploadLink
            ) {
                Text("Add to Soundtrip")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private data class LocalAudioMeta(
    val title: String,
    val artist: String,
    val fileName: String
)

private fun extractAudioMetadata(context: Context, uri: Uri): LocalAudioMeta {
    var displayName = "Uploaded Song"
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    displayName = cursor.getString(idx)?.trim().orEmpty().ifBlank { displayName }
                }
            }
        }
    }
    var metaTitle: String? = null
    var metaArtist: String? = null
    val retriever = MediaMetadataRetriever()
    runCatching {
        retriever.setDataSource(context, uri)
        metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()
        metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()
    }
    runCatching { retriever.release() }

    val cleanBaseName = displayName.substringBeforeLast(".").trim().ifBlank { "Uploaded Song" }
    return LocalAudioMeta(
        title = metaTitle?.takeIf { it.isNotBlank() } ?: cleanBaseName,
        artist = metaArtist?.takeIf { it.isNotBlank() } ?: "Uploaded Audio",
        fileName = displayName
    )
}

@Composable
fun CrewYouTubePlayerStage(
    videoId: String,
    title: String,
    errorMessage: String?,
    onClose: () -> Unit,
    onOpenExternal: () -> Unit,
    onEnded: () -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = CrewTheme.tokens
    var boundPlayer by remember(videoId) { mutableStateOf<YouTubePlayer?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .testTag("youtube_inapp_player_stage")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "YouTube · $title",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onOpenExternal,
                modifier = Modifier.testTag("youtube_open_external_fallback_button")
            ) {
                Text("Open app", fontSize = 11.sp)
            }
            TextButton(
                onClick = onClose,
                modifier = Modifier.testTag("youtube_close_player_button")
            ) {
                Text("Close", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                FilledTonalButton(onClick = onOpenExternal) {
                    Text("Watch on YouTube")
                }
            }
        } else {
            val context = LocalContext.current
            val ypv = remember(context) {
                YouTubePlayerView(context).apply {
                    enableAutomaticInitialization = false
                }
            }

            DisposableEffect(lifecycleOwner, ypv, videoId) {
                lifecycleOwner.lifecycle.addObserver(ypv)
                val listener = object : AbstractYouTubePlayerListener() {
                    override fun onReady(youTubePlayer: YouTubePlayer) {
                        boundPlayer = youTubePlayer
                        youTubePlayer.loadVideo(videoId, 0f)
                    }

                    override fun onStateChange(
                        youTubePlayer: YouTubePlayer,
                        state: PlayerConstants.PlayerState
                    ) {
                        if (state == PlayerConstants.PlayerState.ENDED) {
                            onEnded()
                        }
                    }

                    override fun onError(
                        youTubePlayer: YouTubePlayer,
                        error: PlayerConstants.PlayerError
                    ) {
                        val msg = when (error) {
                            PlayerConstants.PlayerError.VIDEO_NOT_PLAYABLE_IN_EMBEDDED_PLAYER ->
                                "This video blocks embedded playback. Open it in YouTube instead."
                            PlayerConstants.PlayerError.VIDEO_NOT_FOUND ->
                                "Video not found. Try opening YouTube to search."
                            else -> "Couldn't play video in-app. Tap Open app to watch."
                        }
                        onError(msg)
                    }
                }
                val options = com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions.Builder(context)
                    .controls(1)
                    .build()
                runCatching { ypv.initialize(listener, options) }
                    .onFailure { onError("Couldn't initialize YouTube player.") }
                onDispose {
                    boundPlayer = null
                    lifecycleOwner.lifecycle.removeObserver(ypv)
                    runCatching { ypv.release() }
                }
            }

            AndroidView(
                factory = { ypv },
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            )
        }
    }
}

