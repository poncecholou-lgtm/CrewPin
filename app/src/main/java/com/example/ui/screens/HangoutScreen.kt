package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CountdownEntity
import com.example.data.local.JamTrackEntity
import com.example.data.local.MovieNightEntity
import com.example.data.local.PollEntity
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral

@Composable
fun HangoutScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf("Jams", "Movies", "Polls")

    var showTrackDialog by remember { mutableStateOf(false) }
    var showMovieDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showCountdownDialog by remember { mutableStateOf(false) }
    var spunMovie by remember { mutableStateOf<MovieNightEntity?>(null) }
    var reviewMovie by remember { mutableStateOf<MovieNightEntity?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
        ) {
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)) {
                Text("Hangout Hub", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Music jams, movie nights, quick polls & countdowns",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TabRow(selectedTabIndex = tabIndex, containerColor = MaterialTheme.colorScheme.background) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("hangout_tab_${label.lowercase()}")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (tabIndex) {
                    0 -> {
                        // Now Playing Jam Banner
                        uiState.nowPlaying?.let { np ->
                            item {
                                NowPlayingJamCard(
                                    track = np,
                                    onStop = { viewModel.stopJamTrack() },
                                    onOpenLink = { CrewShareHelper.openExternalUrl(context, np.linkUrl) },
                                    onShare = {
                                        CrewShareHelper.shareText(
                                            context,
                                            "Now Playing",
                                            "🎧 Listening together: \"${np.title}\" by ${np.artist}\n${np.linkUrl}"
                                        )
                                    }
                                )
                            }
                        }

                        if (uiState.jamTracks.isNotEmpty()) {
                            item {
                                OutlinedButton(
                                    onClick = {
                                        val list = uiState.jamTracks.mapIndexed { idx, t ->
                                            "${idx + 1}. ${t.title} — ${t.artist} (by ${t.addedBy})"
                                        }.joinToString("\n")
                                        CrewShareHelper.shareText(
                                            context,
                                            "${uiState.settings.crewName} Jam Queue",
                                            "🎶 Our Jam Queue:\n$list"
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share Jam Playlist")
                                }
                            }
                        }

                        if (uiState.jamTracks.isEmpty()) {
                            item {
                                CrewEmptyCard(
                                    icon = Icons.Default.MusicNote,
                                    title = "Start a Music Jam",
                                    subtitle = "Queue songs with your friends, upvote what plays next, and drop Spotify or YouTube links so everyone listens together.",
                                    ctaLabel = "Add First Song",
                                    onCta = { showTrackDialog = true }
                                )
                            }
                        } else {
                            items(uiState.jamTracks, key = { it.id }) { track ->
                                JamTrackCard(
                                    track = track,
                                    onPlay = { viewModel.playJamTrack(track.id) },
                                    onVote = { viewModel.voteJamTrack(track.id) },
                                    onOpenLink = { CrewShareHelper.openExternalUrl(context, track.linkUrl) },
                                    onDelete = { viewModel.deleteJamTrack(track.id) }
                                )
                            }
                        }
                    }

                    1 -> {
                        val unwatched = uiState.movies.filter { !it.watched }
                        if (unwatched.size >= 2) {
                            item {
                                Button(
                                    onClick = { spunMovie = unwatched.random() },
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
                                    subtitle = "Build a crew watchlist, vote on picks, spin the tie-breaker wheel, and rate movies after watching together.",
                                    ctaLabel = "Add Movie",
                                    onCta = { showMovieDialog = true }
                                )
                            }
                        } else {
                            items(uiState.movies, key = { it.id }) { movie ->
                                MovieCard(
                                    movie = movie,
                                    onVote = { viewModel.voteMovie(movie.id) },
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

        FloatingActionButton(
            onClick = {
                when (tabIndex) {
                    0 -> showTrackDialog = true
                    1 -> showMovieDialog = true
                    else -> showPollDialog = true
                }
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("hangout_add_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add hangout item")
        }
    }

    if (showTrackDialog) {
        AddJamTrackDialog(
            members = uiState.memberNames,
            onDismiss = { showTrackDialog = false },
            onSave = { title, artist, mood, link, addedBy ->
                viewModel.addJamTrack(title, artist, mood, link, addedBy)
                showTrackDialog = false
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
            title = { Text("🎲 Tonight's Winner!") },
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

@Composable
private fun NowPlayingJamCard(
    track: JamTrackEntity,
    onStop: () -> Unit,
    onOpenLink: () -> Unit,
    onShare: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
    val bar2 by transition.animateFloat(0.85f, 0.2f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
    val bar3 by transition.animateFloat(0.35f, 0.95f, infiniteRepeatable(tween(520, easing = LinearEasing), RepeatMode.Reverse), label = "b3")

    Card(
        colors = CardDefaults.cardColors(containerColor = GoldenAmber.copy(alpha = 0.14f)),
        border = BorderStroke(1.5.dp, GoldenAmber.copy(alpha = 0.6f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.height(28.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(bar1, bar2, bar3).forEach { h ->
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height((28 * h).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GoldenAmber)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = GoldenAmber)
                    Text(track.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${track.artist.ifBlank { "Unknown" }} • Added by ${track.addedBy}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (track.linkUrl.isNotBlank()) {
                    Button(onClick = onOpenLink) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Open Link")
                    }
                }
                FilledTonalButton(onClick = onShare) { Text("Share") }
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
    onPlay: () -> Unit,
    onVote: () -> Unit,
    onOpenLink: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, if (track.playing) GoldenAmber else MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPlay) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Set now playing", tint = GoldenAmber)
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (track.linkUrl.isNotBlank()) {
                IconButton(onClick = onOpenLink) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "Open song link", modifier = Modifier.size(19.dp))
                }
            }
            TextButton(onClick = onVote) {
                Icon(Icons.Default.ThumbUp, contentDescription = "Upvote song", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("${track.votes}")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove song", modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun MovieCard(
    movie: MovieNightEntity,
    onVote: () -> Unit,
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
            if (!movie.watched) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Chill") }
    var linkUrl by remember { mutableStateOf("") }
    var addedBy by remember { mutableStateOf(members.firstOrNull() ?: "You") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Song to Jam") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Song Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = artist, onValueChange = { artist = it }, label = { Text("Artist") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = linkUrl, onValueChange = { linkUrl = it }, label = { Text("Spotify / YouTube Link (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Chill", "Hype", "Roadtrip", "Late Night", "Throwback").forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m) })
                    }
                }
                Text("Added by", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { p -> FilterChip(selected = addedBy == p, onClick = { addedBy = p }, label = { Text(p) }) }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, artist, mood, linkUrl, addedBy) }, enabled = title.isNotBlank()) { Text("Queue It") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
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
