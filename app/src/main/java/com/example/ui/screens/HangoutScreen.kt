package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.CountdownEntity
import com.example.ui.components.CrewAsyncImage
import com.example.data.local.JamTrackEntity
import com.example.data.local.MovieNightEntity
import com.example.data.local.PollEntity
import com.example.data.music.MusicSearchResult
import com.example.data.music.YouTubeOAuthHelper
import com.example.data.music.PreviewPlayerState
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.MusicSearchUiState
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.YouTubeRed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.IntrinsicSize
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.crewCardShadow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HangoutScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val musicSearchState by viewModel.musicSearchState.collectAsStateWithLifecycle()
    val chartHitsState by viewModel.chartHitsState.collectAsStateWithLifecycle()
    val linkImportState by viewModel.linkImportState.collectAsStateWithLifecycle()
    val liveStreamState by viewModel.liveStreamState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
    val trackMediaCache by viewModel.trackMediaCache.collectAsStateWithLifecycle()
    val spotifyAuthState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
    val youTubeAuthState by viewModel.youTubeAuthState.collectAsStateWithLifecycle()

    val youTubeAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            YouTubeOAuthHelper.handleAuthorizationResult(
                context = context,
                data = result.data,
                onAuthorized = { token -> viewModel.onYouTubeAuthorized(token) },
                onError = { msg -> viewModel.setYouTubeAuthError(msg) }
            )
        } else {
            viewModel.setYouTubeAuthError("YouTube sign-in was canceled.")
        }
    }

    val startYouTubeOAuth: () -> Unit = {
        viewModel.beginYouTubeAuth()
        YouTubeOAuthHelper.authorize(
            context = context,
            onAuthorized = { token -> viewModel.onYouTubeAuthorized(token) },
            onNeedsResolution = { request -> youTubeAuthLauncher.launch(request) },
            onError = { msg -> viewModel.setYouTubeAuthError(msg) }
        )
    }

    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Soundtrip", "Movies", "Polls")

    var showTrackDialog by remember { mutableStateOf(false) }
    var showUploadSongDialog by remember { mutableStateOf(false) }
    var showConnectAccountsDialog by remember { mutableStateOf(false) }
    var showGoLiveDialog by remember { mutableStateOf(false) }
    var showMovieDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var spunMovie by remember { mutableStateOf<MovieNightEntity?>(null) }
    var reviewMovie by remember { mutableStateOf<MovieNightEntity?>(null) }

    LaunchedEffect(uiState.nowPlaying?.id, liveStreamState.tunedInLive) {
        uiState.nowPlaying?.let { viewModel.resolveArtworkIfNeeded(it) }
        viewModel.onNowPlayingChangedRemotely(uiState.nowPlaying, context)
    }

    LaunchedEffect(tabIndex, spotifyAuthState.isConnected) {
        if (tabIndex == 0) {
            viewModel.loadTopHits()
            if (spotifyAuthState.isConnected) {
                viewModel.refreshSpotifyLibrary()
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val tokens = CrewTheme.tokens
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            if (tokens.isSunny) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(tokens.background)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val selected = tabIndex == idx
                            Column(
                                modifier = Modifier
                                    .width(IntrinsicSize.Max)
                                    .minimumInteractiveComponentSize()
                                    .clickable { tabIndex = idx }
                                    .testTag("hangout_tab_${label.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) tokens.accentText else tokens.muted,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 10.dp, bottom = 8.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                        .background(if (selected) tokens.primary else Color.Transparent)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = tokens.border)
                }
            } else {
                PrimaryTabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = tabIndex == idx,
                            onClick = { tabIndex = idx },
                            text = { Text(label, maxLines = 1, fontWeight = FontWeight.SemiBold) },
                            modifier = Modifier.testTag("hangout_tab_${label.lowercase()}")
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .testTag("hangout_lazy_column"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        // In-development notice for Music / Soundtrip
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("music_in_development_banner"),
                                shape = RoundedCornerShape(tokens.cardRadius),
                                color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "Music in development notice",
                                        tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Music (still in development)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Spotify library stats, live listening sync, and track previews are still being improved. Some songs may not have previews yet, and features may change as we build.",
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Real Music Search, Upload & Share Playlist Quick Actions (right at the top)
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (tokens.isSunny) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(22.dp),
                                            color = tokens.primary,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable { showTrackDialog = true }
                                                .testTag("search_real_music_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                CrewIcon(
                                                    name = "search",
                                                    contentDescription = null,
                                                    tint = tokens.onPrimary,
                                                    size = 16.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Search",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.onPrimary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(22.dp),
                                            color = tokens.card,
                                            border = BorderStroke(1.dp, tokens.border),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(22.dp))
                                                .clickable { showUploadSongDialog = true }
                                                .testTag("upload_song_button")
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxSize()
                                            ) {
                                                CrewIcon(
                                                    name = "upload",
                                                    contentDescription = null,
                                                    tint = tokens.text,
                                                    size = 16.dp
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "Upload",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = tokens.text,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { showTrackDialog = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            shape = RoundedCornerShape(22.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("search_real_music_button")
                                        ) {
                                            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Search Music", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                        }
                                        FilledTonalButton(
                                            onClick = { showUploadSongDialog = true },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("upload_song_button")
                                        ) {
                                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Upload Song", maxLines = 1)
                                        }
                                    }
                                }

                                if (!tokens.isSunny && uiState.jamTracks.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { viewModel.sharePlaylistToChat() },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = ElectricSky.copy(alpha = 0.20f),
                                                contentColor = ElectricSky
                                            ),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("share_playlist_chat_button")
                                        ) {
                                            Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Post to Chat", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                CrewShareHelper.shareText(
                                                    context,
                                                    "${uiState.settings.crewName} Soundtrip",
                                                    CrewShareHelper.formatSoundtripShareText(uiState.settings.crewName, uiState.jamTracks)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("share_soundtrip_button")
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share Soundtrip", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        // Connected Spotify Library (Recently Played, Top Tracks, Top Artists, Liked Songs, Playlists)
                        item {
                            SpotifyLibrarySection(
                                spotifyState = spotifyAuthState,
                                audioState = audioState,
                                onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
                                onRefresh = { viewModel.refreshSpotifyLibrary(force = true) },
                                onSelectTimeRange = { range -> viewModel.setSpotifyTopTimeRange(range) },
                                onPlayTrack = { track -> viewModel.toggleTrackPreview(track) },
                                onAddTrackToQueue = { track ->
                                    viewModel.cacheTrackMetadata(track.title, track.artist, track)
                                    viewModel.addJamTrack(
                                        title = track.title,
                                        artist = track.artist,
                                        mood = "Spotify",
                                        linkUrl = track.openSpotifyUrl,
                                        addedBy = uiState.settings.myName
                                    )
                                },
                                onOpenExternalUrl = { url ->
                                    CrewShareHelper.openExternalUrl(context, url)
                                }
                            )
                        }

                        // Connected YouTube Library (Playlists, Liked Videos, Subscriptions)
                        item {
                            YouTubeLibrarySection(
                                youtubeState = youTubeAuthState,
                                onConnectYouTube = startYouTubeOAuth,
                                onRefresh = {
                                    if (youTubeAuthState.isConnected) {
                                        viewModel.refreshYouTubeLibrary(force = true)
                                    } else {
                                        startYouTubeOAuth()
                                    }
                                },
                                onAddVideoToQueue = { video ->
                                    viewModel.addJamTrack(
                                        title = video.title,
                                        artist = video.channelTitle,
                                        mood = "YouTube",
                                        linkUrl = video.videoUrl,
                                        addedBy = uiState.settings.myName
                                    )
                                },
                                onOpenExternalUrl = { url ->
                                    CrewShareHelper.openExternalUrl(context, url)
                                }
                            )
                        }

                        // Real-Time Live Listening Room (Sync & stream what your crew is playing)
                        item {
                            LiveStreamRoomCard(
                                nowPlaying = uiState.nowPlaying,
                                liveState = liveStreamState,
                                audioState = audioState,
                                queueSize = uiState.jamTracks.size,
                                onToggleTuneIn = { enabled -> viewModel.toggleLiveStreamSync(enabled, context) },
                                onToggleAutoPlay = { enabled -> viewModel.setAutoPlayQueue(enabled) },
                                onNextTrack = { viewModel.playNextLiveTrack(context) },
                                onGoLiveClick = { showGoLiveDialog = true }
                            )
                        }

                        if (tokens.isSunny && uiState.jamTracks.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = tokens.softAccent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable { viewModel.sharePlaylistToChat() }
                                            .testTag("share_playlist_chat_button")
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            CrewIcon(name = "nav-chat", contentDescription = null, tint = tokens.accentText, size = 15.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Post to Chat", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText, maxLines = 1)
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = tokens.card,
                                        border = BorderStroke(1.dp, tokens.border),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .clickable {
                                                CrewShareHelper.shareText(
                                                    context,
                                                    "${uiState.settings.crewName} Soundtrip",
                                                    CrewShareHelper.formatSoundtripShareText(uiState.settings.crewName, uiState.jamTracks)
                                                )
                                            }
                                            .testTag("share_soundtrip_button")
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxSize()
                                        ) {
                                            CrewIcon(name = "share", contentDescription = null, tint = tokens.text, size = 15.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Share", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tokens.text, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }

                        if (uiState.settings.showBeginnerGuide) {
                            item {
                                BeginnerQuickGuideCard(
                                    title = "Soundtrip Quick Start",
                                    accent = ElectricSky,
                                    steps = listOf(
                                        "🔎" to "Search real songs, check Trending Hits, or upload MP3/Spotify/YouTube tracks.",
                                        "🎧" to "Link your Spotify & YouTube accounts and post your Music Taste right in Crew Chat.",
                                        "🎶" to "Tap Post to Chat or Share Soundtrip so everyone gets clickable music links!"
                                    ),
                                    onDismiss = { viewModel.dismissBeginnerGuide() }
                                )
                            }
                        }

                        // Connected Spotify & YouTube + Share Music Taste card
                        item {
                            MusicTasteAndConnectCard(
                                settings = uiState.settings,
                                spotifyState = spotifyAuthState,
                                onEditConnectClick = { showConnectAccountsDialog = true },
                                onShareTasteInApp = { viewModel.shareMusicTasteToChat() },
                                onShareTasteExternal = {
                                    val card = CrewShareHelper.formatMusicTasteText(
                                        name = uiState.settings.myName,
                                        emoji = uiState.settings.myEmoji,
                                        settings = uiState.settings
                                    )
                                    CrewShareHelper.shareText(context, "${uiState.settings.myName}'s Music Taste", card)
                                },
                                onOpenSpotifyAccount = {
                                    CrewShareHelper.openExternalUrl(
                                        context,
                                        CrewShareHelper.spotifyProfileUrl(uiState.settings.spotifyAccount)
                                    )
                                },
                                onOpenYouTubeAccount = {
                                    CrewShareHelper.openExternalUrl(
                                        context,
                                        CrewShareHelper.youtubeChannelUrl(uiState.settings.youtubeAccount)
                                    )
                                }
                            )
                        }

                        // Now Playing Soundtrip Deck
                        uiState.nowPlaying?.let { np ->
                            item {
                                val cached = trackMediaCache[trackCacheKey(np.title, np.artist)]
                                NowPlayingJamCard(
                                    track = np,
                                    artworkUrl = cached?.artworkUrl,
                                    audioState = audioState,
                                    onToggleAudio = { viewModel.toggleJamPreview(np, context) },
                                    onStop = {
                                        viewModel.stopAudioPreview()
                                        viewModel.stopJamTrack()
                                    },
                                    onOpenSpotify = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.spotifyLinkForTrack(np.title, np.artist, np.linkUrl)
                                        )
                                    },
                                    onOpenYouTube = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.youtubeLinkForTrack(np.title, np.artist, np.linkUrl)
                                        )
                                    },
                                    onOpenYtMusic = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.youtubeMusicLinkForTrack(np.title, np.artist)
                                        )
                                    },
                                    onShare = {
                                        val sp = CrewShareHelper.spotifyLinkForTrack(np.title, np.artist, np.linkUrl)
                                        val yt = CrewShareHelper.youtubeLinkForTrack(np.title, np.artist, np.linkUrl)
                                        CrewShareHelper.shareText(
                                            context,
                                            "Now Playing Soundtrip",
                                            "🎧 Listening together: \"${np.title}\" by ${np.artist}\nSpotify: $sp\nYouTube: $yt"
                                        )
                                    }
                                )
                            }
                        }

                        if (uiState.jamTracks.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.MusicNote,
                                    title = "Build Your Crew Soundtrip",
                                    subtitle = "Search real songs, preview 30-second clips in-app, upvote what plays next, and open directly in Spotify or YouTube!",
                                    ctaLabel = "Search & Add First Song",
                                    onCta = { showTrackDialog = true }
                                )
                            }
                        } else {
                            items(uiState.jamTracks, key = { it.id }) { track ->
                                LaunchedEffect(track.id) {
                                    viewModel.resolveArtworkIfNeeded(track)
                                }
                                val cached = trackMediaCache[trackCacheKey(track.title, track.artist)]
                                JamTrackCard(
                                    track = track,
                                    artworkUrl = cached?.artworkUrl,
                                    audioState = audioState,
                                    onPlayQueue = { viewModel.broadcastTrackLive(track, context) },
                                    onTogglePreview = { viewModel.toggleJamPreview(track, context) },
                                    onVote = { viewModel.voteJamTrack(track.id) },
                                    onOpenSpotify = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.spotifyLinkForTrack(track.title, track.artist, track.linkUrl)
                                        )
                                    },
                                    onOpenYouTube = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.youtubeLinkForTrack(track.title, track.artist, track.linkUrl)
                                        )
                                    },
                                    onDelete = { viewModel.deleteJamTrack(track.id) }
                                )
                            }
                        }

                        // Live Trending Song Hits (Spotify & YouTube charts + 30s previews)
                        item {
                            SongHitsSectionCard(
                                chartState = chartHitsState,
                                audioState = audioState,
                                onSelectRegion = { region -> viewModel.setPreferredHitsRegion(region) },
                                onRefresh = { viewModel.loadTopHits(force = true) },
                                onOpenSpotifyCharts = {
                                    CrewShareHelper.openExternalUrl(context, CrewShareHelper.spotifyChartsUrl())
                                },
                                onOpenYouTubeCharts = {
                                    CrewShareHelper.openExternalUrl(context, CrewShareHelper.youtubeChartsUrl())
                                },
                                onTogglePreview = { hit -> viewModel.toggleChartHitPreview(hit) },
                                onQueueHit = { hit ->
                                    viewModel.cacheTrackMetadata(hit.track.title, hit.track.artist, hit.track)
                                    viewModel.addJamTrack(
                                        title = hit.track.title,
                                        artist = hit.track.artist,
                                        mood = hit.track.genre.ifBlank { "Top Hit" }.take(28),
                                        linkUrl = hit.track.spotifySearchUrl,
                                        addedBy = uiState.settings.myName
                                    )
                                },
                                onOpenSpotify = { hit ->
                                    CrewShareHelper.openExternalUrl(context, hit.track.spotifySearchUrl)
                                },
                                onOpenYouTube = { hit ->
                                    CrewShareHelper.openExternalUrl(context, hit.track.youtubeSearchUrl)
                                }
                            )
                        }
                    }

                    1 -> {
                        val unwatched = uiState.movies.filter { !it.watched }
                        if (unwatched.size >= 2) {
                            item {
                                Button(
                                    onClick = { spunMovie = unwatched.random() },
                                    colors = ButtonDefaults.buttonColors(containerColor = LavenderPop),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("spin_movie_wheel_button")
                                ) {
                                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Spin to Pick Tonight's Movie")
                                }
                            }
                        }
                        if (uiState.movies.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.Movie,
                                    title = "Plan a Movie Night",
                                    subtitle = "Build a crew watchlist, vote on picks, watch YouTube trailers, spin the tie-breaker wheel, and rate movies after watching together.",
                                    ctaLabel = "Add Movie",
                                    onCta = { showMovieDialog = true }
                                )
                            }
                        } else {
                            items(uiState.movies, key = { it.id }) { movie ->
                                MovieCard(
                                    movie = movie,
                                    onVote = { viewModel.voteMovie(movie.id) },
                                    onWatchTrailer = {
                                        CrewShareHelper.openExternalUrl(
                                            context,
                                            CrewShareHelper.youtubeTrailerLink(movie.title)
                                        )
                                    },
                                    onMarkWatched = { reviewMovie = movie },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            movie.title,
                                            "🎬 Movie Night Pick: ${movie.title} (${movie.genre} • ${movie.platform}) — ${movie.votes} votes!"
                                        )
                                    },
                                    onDelete = { viewModel.deleteMovie(movie.id) }
                                )
                            }
                        }
                    }

                    2 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Countdowns", style = MaterialTheme.typography.titleLarge)
                                FilledTonalButton(onClick = { showCountdownDialog = true }) {
                                    Icon(Icons.Default.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Add")
                                }
                            }
                        }
                        if (uiState.countdowns.isNotEmpty()) {
                            items(uiState.countdowns, key = { "cd_${it.id}" }) { cd ->
                                CountdownCard(cd = cd, onDelete = { viewModel.deleteCountdown(cd.id) })
                            }
                        }
                        item {
                            Text("Quick Polls", style = MaterialTheme.typography.titleLarge)
                        }
                        if (uiState.polls.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.Poll,
                                    title = "End Group Debates Fast",
                                    subtitle = "Post a 5-second poll like \"Where should we eat?\" and tap options to tally votes.",
                                    ctaLabel = "Create Poll",
                                    onCta = { showPollDialog = true }
                                )
                            }
                        } else {
                            items(uiState.polls, key = { "poll_${it.id}" }) { poll ->
                                PollCard(
                                    poll = poll,
                                    onVote = { idx -> viewModel.votePoll(poll, idx) },
                                    onShare = {
                                        val summary = poll.options.zip(poll.safeVoteCounts)
                                            .joinToString("\n") { (opt, v) -> "• $opt: $v votes" }
                                        CrewShareHelper.shareText(context, poll.question, "📊 ${poll.question}\n$summary")
                                    },
                                    onDelete = { viewModel.deletePoll(poll.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTrackDialog) {
        AddJamTrackDialog(
            members = uiState.memberNames,
            searchState = musicSearchState,
            audioState = audioState,
            onSearch = { viewModel.searchMusic(it) },
            onTogglePreview = { viewModel.toggleSearchResultPreview(it) },
            onPickSearchResult = { result, mood, addedBy ->
                viewModel.stopAudioPreview()
                viewModel.cacheTrackMetadata(result.title, result.artist, result)
                viewModel.addJamTrack(
                    title = result.title,
                    artist = result.artist,
                    mood = mood,
                    linkUrl = result.spotifySearchUrl,
                    addedBy = addedBy
                )
                viewModel.clearMusicSearch()
                showTrackDialog = false
            },
            onDismiss = {
                viewModel.stopAudioPreview()
                viewModel.clearMusicSearch()
                showTrackDialog = false
            },
            onSaveManual = { title, artist, mood, link, addedBy ->
                viewModel.stopAudioPreview()
                val safeLink = link.trim().ifBlank { CrewShareHelper.spotifyLinkForTrack(title, artist) }
                viewModel.addJamTrack(title, artist, mood, safeLink, addedBy)
                viewModel.clearMusicSearch()
                showTrackDialog = false
            }
        )
    }

    if (showGoLiveDialog) {
        GoLiveListeningDialog(
            signatureAnthem = uiState.settings.signatureAnthem,
            searchState = musicSearchState,
            onSearch = { viewModel.searchMusic(it) },
            onBroadcastSong = { title, artist, mood, linkUrl ->
                viewModel.broadcastCurrentlyListening(title, artist, mood, linkUrl, context)
                viewModel.clearMusicSearch()
                showGoLiveDialog = false
            },
            onDismiss = {
                viewModel.clearMusicSearch()
                showGoLiveDialog = false
            }
        )
    }

    if (showConnectAccountsDialog) {
        ConnectMusicAccountsDialog(
            currentSettings = uiState.settings,
            currentUserEmail = uiState.currentUserEmail,
            spotifyState = spotifyAuthState,
            youtubeState = youTubeAuthState,
            onConnectSpotifyOAuth = { viewModel.connectSpotifyWithAuth(context) },
            onDisconnectSpotify = { viewModel.disconnectSpotifyAuth() },
            onToggleAutoStreamSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onConnectYouTubeOAuth = startYouTubeOAuth,
            onDisconnectYouTube = { viewModel.disconnectYouTube() },
            onDismiss = { showConnectAccountsDialog = false },
            onSave = { spotify, youtube, genres, artists, anthem ->
                viewModel.updateMusicConnections(spotify, youtube, genres, artists, anthem)
                showConnectAccountsDialog = false
            }
        )
    }

    if (showUploadSongDialog) {
        UploadSongDialog(
            members = uiState.memberNames,
            importState = linkImportState,
            onLookupLink = { url -> viewModel.importMusicLink(url) },
            onClearLink = { viewModel.clearImportedLink() },
            onUploadFromLink = { meta, finalTitle, finalArtist, mood, addedBy ->
                viewModel.addJamTrack(
                    title = finalTitle,
                    artist = finalArtist,
                    mood = mood,
                    linkUrl = meta.canonicalUrl.take(300),
                    addedBy = addedBy
                )
                viewModel.clearImportedLink()
                showUploadSongDialog = false
            },
            onUploadAudioFile = { title, artist, localUri, mood, addedBy ->
                viewModel.uploadLocalSong(title, artist, localUri, mood, addedBy)
                viewModel.clearImportedLink()
                showUploadSongDialog = false
            },
            onDismiss = {
                viewModel.clearImportedLink()
                showUploadSongDialog = false
            }
        )
    }

    if (showMovieDialog) {
        AddMovieDialog(
            members = uiState.memberNames,
            onDismiss = { showMovieDialog = false },
            onSave = { title, genre, platform, by ->
                viewModel.addMovie(title, genre, platform, by, null)
                showMovieDialog = false
            }
        )
    }

    if (showPollDialog) {
        AddPollDialog(
            onDismiss = { showPollDialog = false },
            onSave = { q, opts ->
                viewModel.addPoll(q, opts)
                showPollDialog = false
            }
        )
    }

    if (showCountdownDialog) {
        AddCountdownDialog(
            onDismiss = { showCountdownDialog = false },
            onSave = { title, emoji, targetMs ->
                viewModel.addCountdown(title, emoji, targetMs)
                showCountdownDialog = false
            }
        )
    }

    spunMovie?.let { pick ->
        AlertDialog(
            onDismissRequest = { spunMovie = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, tint = ElectricSky)
                    Text("Tonight's Pick")
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(pick.title, style = MaterialTheme.typography.headlineMedium, color = ElectricSky)
                    Text("${pick.genre} • ${pick.platform} • Suggested by ${pick.suggestedBy}")
                }
            },
            confirmButton = {
                Button(onClick = {
                    CrewShareHelper.shareText(
                        context,
                        "Movie Night Pick!",
                        "🎬 The wheel chose: ${pick.title} (${pick.platform})! Grab snacks."
                    )
                    spunMovie = null
                }) {
                    Text("Share to Crew")
                }
            },
            dismissButton = { TextButton(onClick = { spunMovie = null }) { Text("Close") } }
        )
    }

    reviewMovie?.let { movie ->
        MarkWatchedDialog(
            movie = movie,
            onDismiss = { reviewMovie = null },
            onSave = { rating, review ->
                viewModel.markMovieWatched(movie.id, rating, review)
                reviewMovie = null
            }
        )
    }
}

private fun trackCacheKey(title: String, artist: String): String =
    "${title.trim().lowercase()}|${artist.trim().lowercase()}"

@Composable
private fun NowPlayingJamCard(
    track: JamTrackEntity,
    artworkUrl: String?,
    audioState: PreviewPlayerState,
    onToggleAudio: () -> Unit,
    onStop: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenYtMusic: () -> Unit,
    onShare: () -> Unit
) {
    val isPreviewActive = audioState.activeTrackId == track.id
    val isPlayingAudio = isPreviewActive && audioState.isPlaying
    val isBufferingAudio = isPreviewActive && audioState.isBuffering

    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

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
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(tokens.softAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            CrewAsyncImage(
                                model = artworkUrl,
                                contentDescription = "${track.title} album art",
                                contentScale = ContentScale.Crop,
                                aspectRatio = 1f,
                                shape = RoundedCornerShape(tokens.tileRadius),
                                showRetryText = false,
                                compactFallback = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CrewIcon(
                                name = "song",
                                contentDescription = null,
                                tint = tokens.accentText,
                                size = 24.dp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.height(12.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                listOf(bar1, bar2, bar3).forEach { h ->
                                    Box(
                                        modifier = Modifier
                                            .width(2.5.dp)
                                            .height((12 * h).dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(tokens.primary)
                                    )
                                }
                            }
                            Text(
                                text = "NOW PLAYING",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = tokens.accentText
                            )
                        }
                        Text(
                            text = track.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist.ifBlank { "Unknown" }} · Added by ${track.addedBy}",
                            fontSize = 12.sp,
                            color = tokens.muted,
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
                        color = tokens.primary,
                        trackColor = tokens.softAccent
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.primary,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onToggleAudio)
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
                                    color = tokens.onPrimary
                                )
                            } else {
                                CrewIcon(
                                    name = if (isPlayingAudio) "pause" else "play",
                                    contentDescription = null,
                                    tint = tokens.onPrimary,
                                    size = 14.dp
                                )
                            }
                            Text(
                                text = if (isPlayingAudio) "Pause 30s" else "Play 30s",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.onPrimary
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.noteMint.background,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenSpotify)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text("Spotify", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.noteMint.text)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.notePink.background,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenYouTube)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text("YouTube", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.notePink.text)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.noteYellow.background,
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenYtMusic)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text("YT Music", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.noteYellow.text)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onShare)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            CrewIcon(name = "share", contentDescription = null, tint = tokens.text, size = 14.dp)
                            Text("Share", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.text)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .height(36.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onStop)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.liveCoral)
                        }
                    }
                }
            }
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(listOf(GoldenAmber, SunsetCoral, LavenderPop))
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(listOf(GoldenAmber.copy(alpha = 0.28f), SunsetCoral.copy(alpha = 0.28f)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artworkUrl.isNullOrBlank()) {
                        CrewAsyncImage(
                            model = artworkUrl,
                            contentDescription = "${track.title} album art",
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
                            tint = SpotifyGreen,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.height(14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(bar1, bar2, bar3).forEach { h ->
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height((14 * h).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(GoldenAmber)
                                )
                            }
                        }
                        Text(
                            text = "NOW PLAYING SOUNDTRIP",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldenAmber
                        )
                    }
                    Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${track.artist.ifBlank { "Unknown" }} • Added by ${track.addedBy}",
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
                    color = GoldenAmber,
                    trackColor = MaterialTheme.colorScheme.outlineVariant
                )
            }

            // Primary Playback + Platform Launchers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val playTokens = CrewTheme.tokens
                Button(
                    onClick = onToggleAudio,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (playTokens.isSunny) playTokens.primary else GoldenAmber,
                        contentColor = if (playTokens.isSunny) playTokens.onPrimary else playTokens.onAmberDark
                    )
                ) {
                    if (isBufferingAudio) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = if (playTokens.isSunny) playTokens.onPrimary else playTokens.onAmberDark
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlayingAudio) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (isPlayingAudio) "Pause 30s" else "Play 30s")
                }

                FilledTonalButton(
                    onClick = onOpenSpotify,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SpotifyGreen.copy(alpha = 0.20f),
                        contentColor = SpotifyGreen
                    )
                ) {
                    Text("Spotify", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onOpenYouTube,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = YouTubeRed.copy(alpha = 0.20f),
                        contentColor = YouTubeRed
                    )
                ) {
                    Text("YouTube", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onOpenYtMusic,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = SunsetCoral.copy(alpha = 0.20f),
                        contentColor = SunsetCoral
                    )
                ) {
                    Text("YT Music", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share")
                }

                OutlinedButton(onClick = onStop) {
                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop")
                }
            }
        }
    }
}

@Composable
private fun JamTrackCard(
    track: JamTrackEntity,
    artworkUrl: String?,
    audioState: PreviewPlayerState,
    onPlayQueue: () -> Unit,
    onTogglePreview: () -> Unit,
    onVote: () -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenYouTube: () -> Unit,
    onDelete: () -> Unit
) {
    val isPreviewPlaying = audioState.activeTrackId == track.id && audioState.isPlaying
    val isBuffering = audioState.activeTrackId == track.id && audioState.isBuffering
    val tokens = CrewTheme.tokens

    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            shape = cardShape,
            color = tokens.card,
            border = if (track.playing) BorderStroke(1.dp, tokens.primary.copy(alpha = 0.45f)) else null,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(tokens.tileRadius))
                            .background(tokens.softAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!artworkUrl.isNullOrBlank()) {
                            CrewAsyncImage(
                                model = artworkUrl,
                                contentDescription = "${track.title} cover",
                                contentScale = ContentScale.Crop,
                                aspectRatio = 1f,
                                shape = RoundedCornerShape(tokens.tileRadius),
                                showRetryText = false,
                                compactFallback = true,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CrewIcon(name = "song", contentDescription = null, tint = tokens.accentText, size = 20.dp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = track.title,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = tokens.noteYellow.background
                            ) {
                                Text(
                                    text = track.mood,
                                    style = BadgeTextStyle,
                                    color = tokens.badgeYellowText,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "${track.artist.ifBlank { "Unknown" }} · by ${track.addedBy}",
                            fontSize = 12.sp,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onPlayQueue),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(tokens.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                CrewIcon(name = "play", contentDescription = "Set now playing", tint = tokens.onPrimary, size = 14.dp)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onDelete),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(name = "delete", contentDescription = "Remove song", tint = tokens.muted, size = 18.dp)
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.softAccent,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onTogglePreview)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isBuffering) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = tokens.accentText)
                            } else {
                                CrewIcon(
                                    name = if (isPreviewPlaying) "pause" else "play",
                                    contentDescription = null,
                                    tint = tokens.accentText,
                                    size = 13.dp
                                )
                            }
                            Text(
                                text = if (isPreviewPlaying) "Pause" else "Preview 30s",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentText
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.noteMint.background,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenSpotify)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text("Spotify", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.noteMint.text)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.notePink.background,
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenYouTube)
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                            Text("YouTube", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.notePink.text)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.border),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onVote)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CrewIcon(name = "like", contentDescription = "Upvote song", tint = tokens.accentText, size = 13.dp)
                            Text("${track.votes}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
                        }
                    }
                }
            }
        }
        return
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, if (track.playing) GoldenAmber else MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldenAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artworkUrl.isNullOrBlank()) {
                        CrewAsyncImage(
                            model = artworkUrl,
                            contentDescription = "${track.title} cover",
                            contentScale = ContentScale.Crop,
                            aspectRatio = 1f,
                            shape = RoundedCornerShape(10.dp),
                            showRetryText = false,
                            compactFallback = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = GoldenAmber)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TagPill(track.mood, GoldenAmber)
                    }
                    Text(
                        text = "${track.artist.ifBlank { "Unknown" }} • by ${track.addedBy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onPlayQueue) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Set now playing",
                        tint = GoldenAmber
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remove song", modifier = Modifier.size(19.dp))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = onTogglePreview,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (isPreviewPlaying) "Pause" else "Preview 30s", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onOpenSpotify,
                    border = BorderStroke(1.dp, SpotifyGreen.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Spotify", color = SpotifyGreen, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onOpenYouTube,
                    border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("YouTube", color = YouTubeRed, style = MaterialTheme.typography.labelMedium)
                }

                TextButton(onClick = onVote) {
                    Icon(Icons.Default.ThumbUp, contentDescription = "Upvote song", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("${track.votes}")
                }
            }
        }
    }
}

@Composable
private fun MovieCard(
    movie: MovieNightEntity,
    onVote: () -> Unit,
    onWatchTrailer: () -> Unit,
    onMarkWatched: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, if (movie.watched) MintPulse.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(movie.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f, fill = false))
                        TagPill(if (movie.watched) "WATCHED" else movie.platform, if (movie.watched) MintPulse else ElectricSky)
                    }
                    Text(
                        text = "${movie.genre} • Suggested by ${movie.suggestedBy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share movie", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete movie", modifier = Modifier.size(20.dp))
                }
            }
            if (movie.watched && movie.ratingInt > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(movie.ratingInt) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = GoldenAmber, modifier = Modifier.size(15.dp))
                    }
                    if (movie.crewReview.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(movie.crewReview, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!movie.watched) {
                    FilledTonalButton(onClick = onVote) {
                        Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Vote (${movie.votes})")
                    }
                    OutlinedButton(onClick = onMarkWatched) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Watched")
                    }
                }
                OutlinedButton(
                    onClick = onWatchTrailer,
                    border = BorderStroke(1.dp, YouTubeRed.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.PlayCircle, contentDescription = null, tint = YouTubeRed, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("YouTube Trailer", color = YouTubeRed)
                }
            }
        }
    }
}

@Composable
private fun CountdownCard(cd: CountdownEntity, onDelete: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(cd.emoji, fontSize = 26.sp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(cd.title, style = MaterialTheme.typography.titleMedium)
                Text(formatDateShort(cd.targetAtMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TagPill(formatRemaining(cd.targetAtMs), SunsetCoral)
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete countdown", modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun PollCard(
    poll: PollEntity,
    onVote: (Int) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val total = poll.totalVotes.coerceAtLeast(1)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(poll.question, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = onShare) {
                    Icon(Icons.Default.Share, contentDescription = "Share poll", modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete poll", modifier = Modifier.size(19.dp))
                }
            }
            poll.options.forEachIndexed { idx, opt ->
                val votes = poll.safeVoteCounts.getOrElse(idx) { 0 }
                val ratio = votes.toFloat() / total.toFloat()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { onVote(idx) }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(opt, style = MaterialTheme.typography.bodyMedium)
                        Text("$votes", style = MaterialTheme.typography.labelMedium, color = SunsetCoral)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = SunsetCoral,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    )
                }
            }
            Text(
                text = "${poll.totalVotes} total vote${if (poll.totalVotes == 1) "" else "s"} • tap any choice to vote",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddJamTrackDialog(
    members: List<String>,
    searchState: MusicSearchUiState,
    audioState: PreviewPlayerState,
    onSearch: (String) -> Unit,
    onTogglePreview: (MusicSearchResult) -> Unit,
    onPickSearchResult: (MusicSearchResult, String, String) -> Unit,
    onDismiss: () -> Unit,
    onSaveManual: (String, String, String, String, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showManualFields by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Chill") }
    var linkUrl by remember { mutableStateOf("") }
    var addedBy by remember { mutableStateOf(members.firstOrNull() ?: "You") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Song to Soundtrip") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Search real songs (auto-links Spotify, YouTube & 30s audio preview):",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Song or Artist") },
                        placeholder = { Text("e.g. Dua Lipa, SZA, Eraserheads") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch(searchQuery) }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("music_search_input")
                    )
                    FilledTonalButton(
                        onClick = { onSearch(searchQuery) },
                        enabled = searchQuery.isNotBlank() && !searchState.isSearching
                    ) {
                        Icon(Icons.Default.Search, contentDescription = "Search real songs")
                    }
                }

                // Beginner-friendly 1-tap mood searches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("OPM Hits", "Lo-Fi Chill", "Roadtrip Pop", "Late Night R&B", "K-Pop").forEach { preset ->
                        FilterChip(
                            selected = searchQuery == preset,
                            onClick = {
                                searchQuery = preset
                                onSearch(preset)
                            },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }

                Text("Vibe", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Chill", "Hype", "Roadtrip", "Late Night", "Throwback").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }

                Text("Added by", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { p -> FilterChip(selected = addedBy == p, onClick = { addedBy = p }, label = { Text(p) }) }
                }

                if (searchState.isSearching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Searching real songs…", style = MaterialTheme.typography.bodySmall)
                    }
                }

                searchState.errorMessage?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (searchState.results.isNotEmpty()) {
                    Text(
                        text = "Tap a song to queue (${searchState.results.size} found):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MintPulse
                    )
                    searchState.results.take(6).forEach { res ->
                        val isPlaying = audioState.activeTrackId == "search_${res.id}" && audioState.isPlaying
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPickSearchResult(res, mood, addedBy) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GoldenAmber.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!res.artworkUrl.isNullOrBlank()) {
                                        CrewAsyncImage(
                                            model = res.artworkUrl,
                                            contentDescription = res.title,
                                            contentScale = ContentScale.Crop,
                                            aspectRatio = 1f,
                                            shape = RoundedCornerShape(8.dp),
                                            showRetryText = false,
                                            compactFallback = true,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = GoldenAmber)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(res.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(res.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onTogglePreview(res) }) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayCircle,
                                        contentDescription = "Preview 30s",
                                        tint = GoldenAmber
                                    )
                                }
                                Icon(Icons.Default.Add, contentDescription = "Queue song", tint = MintPulse)
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { showManualFields = !showManualFields },
                    modifier = Modifier.align(Alignment.Start)
                ) {
                    Text(if (showManualFields) "Hide manual entry" else "Or paste a Spotify / YouTube link manually")
                }

                AnimatedVisibility(visible = showManualFields) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = linkUrl, onValueChange = { linkUrl = it }, label = { Text("Spotify / YouTube URL (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        },
        confirmButton = {
            if (showManualFields) {
                Button(
                    onClick = { onSaveManual(title, artist, mood, linkUrl, addedBy) },
                    enabled = title.isNotBlank()
                ) { Text("Queue Song") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddMovieDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var genre by remember { mutableStateOf("Comedy") }
    var platform by remember { mutableStateOf("Netflix") }
    var by by remember { mutableStateOf(members.firstOrNull() ?: "You") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Suggest Movie Night") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Movie / Show Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Comedy", "Horror", "Sci-Fi", "Anime", "Drama", "Action").forEach { g ->
                        FilterChip(selected = genre == g, onClick = { genre = g }, label = { Text(g) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Netflix", "Disney+", "YouTube", "Theater", "Other").forEach { p ->
                        FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { m -> FilterChip(selected = by == m, onClick = { by = m }, label = { Text(m) }) }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, genre, platform, by) }, enabled = title.isNotBlank()) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MarkWatchedDialog(
    movie: MovieNightEntity,
    onDismiss: () -> Unit,
    onSave: (Int, String) -> Unit
) {
    var rating by remember { mutableIntStateOf(5) }
    var review by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rate \"${movie.title}\"") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row {
                    (1..5).forEach { s ->
                        IconButton(onClick = { rating = s }) {
                            Icon(Icons.Default.Star, contentDescription = "$s stars", tint = if (s <= rating) GoldenAmber else MaterialTheme.colorScheme.outline)
                        }
                    }
                }
                OutlinedTextField(value = review, onValueChange = { review = it }, label = { Text("Crew Review (Optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(rating, review) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPollDialog(
    onDismiss: () -> Unit,
    onSave: (String, List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Quick Poll") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = question, onValueChange = { question = it }, label = { Text("Question") }, placeholder = { Text("Where should we eat?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 3 (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(question, listOf(opt1, opt2, opt3)) },
                enabled = question.isNotBlank() && opt1.isNotBlank() && opt2.isNotBlank()
            ) {
                Text("Post Poll")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCountdownDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("🎉") }
    var daysAhead by remember { mutableLongStateOf(7L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Countdown") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Name") }, placeholder = { Text("e.g., Beach Trip, Sam's Birthday") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("🎉", "🏖️", "🎂", "🎤", "🍿", "🚗").forEach { e ->
                        FilterChip(selected = emoji == e, onClick = { emoji = e }, label = { Text(e) })
                    }
                }
                Text("Days from now", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1L, 3L, 7L, 14L, 30L, 90L).forEach { d ->
                        FilterChip(selected = daysAhead == d, onClick = { daysAhead = d }, label = { Text("${d}d") })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, emoji, System.currentTimeMillis() + daysAhead * 24 * 60 * 60_000L) },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
