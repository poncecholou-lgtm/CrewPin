package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.material3.ripple
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ArcadeRoundDoc
import com.example.data.local.ArcadeScoreDoc
import com.example.data.local.ArcadeVoteDoc
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

internal enum class ArcadeGameMode(val label: String) {
    REFLEX("Reflex"),
    MOST_LIKELY("Most Likely"),
    MATCH("Match")
}

internal enum class ReactionPhase {
    IDLE,
    WAITING,
    GO,
    TOO_EARLY,
    RESULT
}

internal data class ReactionRank(val badge: String, val label: String)

internal fun gradeReactionMs(ms: Long): ReactionRank = when {
    ms < 240L -> ReactionRank("⚡", "Lightning")
    ms < 320L -> ReactionRank("🔥", "Sharp")
    ms < 420L -> ReactionRank("😎", "Solid")
    else -> ReactionRank("🐢", "Sleepy")
}

internal val CREW_MOST_LIKELY_PROMPTS = listOf(
    "reply 'OTW' while still in bed",
    "order two extra dishes 'for the table'",
    "plan a spontaneous 2 AM food run",
    "lose their phone while holding it",
    "laugh so hard they stop making sound",
    "fall asleep first on a group movie night",
    "forget what they walked into the room for",
    "turn a 15-minute errand into a 3-hour detour",
    "become best friends with a random dog",
    "bring snacks for everyone without being asked",
    "win trivia purely by guessing",
    "take 40 photos of the sunset and keep 1",
    "send a 4-minute voice note instead of texting",
    "accidentally spoil a show and immediately apologize",
    "say 'I'm saving money' and buy iced coffee daily",
    "remember everyone's exact coffee order",
    "show up early and still apologize for being late",
    "start a group chant over something tiny",
    "keep the aux cord for the entire road trip",
    "turn any hangout into a mini-tournament"
)

internal fun shuffledPrompts(seed: Long): List<String> {
    return CREW_MOST_LIKELY_PROMPTS.shuffled(Random(seed))
}

internal fun resolveVoteWinner(votes: Map<String, Int>): Pair<String, Int>? {
    return votes.entries
        .filter { it.value > 0 }
        .maxByOrNull { it.value }
        ?.let { it.key to it.value }
}

internal data class MemoryCardState(
    val id: Int,
    val emoji: String,
    val label: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false
)

internal val MEMORY_CARD_POOL = listOf(
    "☕" to "Coffee",
    "🍜" to "Ramen",
    "🎤" to "Karaoke",
    "🎮" to "Gaming",
    "🚗" to "Roadtrip",
    "📸" to "Photo",
    "🍕" to "Pizza",
    "🎧" to "Music",
    "🌅" to "Sunset",
    "🧋" to "Boba"
)

internal fun buildMemoryDeck(seed: Long, pairCount: Int = 6): List<MemoryCardState> {
    val rng = Random(seed)
    val chosen = MEMORY_CARD_POOL.shuffled(rng).take(pairCount.coerceIn(2, MEMORY_CARD_POOL.size))
    return chosen.flatMapIndexed { pairIdx, (emoji, label) ->
        listOf(
            MemoryCardState(id = pairIdx * 2, emoji = emoji, label = label),
            MemoryCardState(id = pairIdx * 2 + 1, emoji = emoji, label = label)
        )
    }.shuffled(rng)
}

internal fun calculateMatchStars(moves: Int, pairCount: Int = 6): Int = when {
    moves <= pairCount + 3 -> 3
    moves <= pairCount * 2 + 1 -> 2
    else -> 1
}

internal fun resolveCrewRoster(memberNames: List<String>, myName: String): List<String> {
    val cleaned = memberNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    return when {
        cleaned.size >= 2 -> cleaned
        cleaned.size == 1 -> listOf(cleaned.first(), "Bestie", "MVP", "Wildcard")
        myName.isNotBlank() -> listOf(myName.trim(), "Bestie", "MVP", "Wildcard")
        else -> listOf("You", "Bestie", "MVP", "Wildcard")
    }
}

private val TabularNumStyle = TextStyle(fontFeatureSettings = "tnum")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewArcadeSheet(
    memberNames: List<String>,
    myName: String,
    currentUserId: String = "",
    arcadeScores: List<ArcadeScoreDoc> = emptyList(),
    mostLikelyRound: ArcadeRoundDoc? = null,
    mostLikelyVotes: List<ArcadeVoteDoc> = emptyList(),
    onRecordReflexScore: (Long) -> Unit = {},
    onResetMyReflexScore: () -> Unit = {},
    onRecordMatchScore: (Int, Int) -> Unit = { _, _ -> },
    onCastMostLikelyVote: (Int, String) -> Unit = { _, _ -> },
    onUpdateMostLikelyRound: (Int, Int, Long, Boolean) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember { mutableStateOf(ArcadeGameMode.REFLEX) }
    val cleanMyName = myName.trim().ifBlank { "You" }
    val roster = remember(memberNames, cleanMyName) { resolveCrewRoster(memberNames, cleanMyName) }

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
                .padding(bottom = 28.dp)
                .testTag("crew_arcade_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Crew Arcade",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.text
                    )
                    Text(
                        text = "Live with your crew · play on your own phone",
                        fontSize = 12.sp,
                        color = tokens.muted
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("arcade_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close arcade",
                        tint = tokens.muted
                    )
                }
            }

            // Mode selector bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ArcadeGameMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    val icon = when (mode) {
                        ArcadeGameMode.REFLEX -> Icons.Default.Bolt
                        ArcadeGameMode.MOST_LIKELY -> Icons.Default.Groups
                        ArcadeGameMode.MATCH -> Icons.Default.GridView
                    }
                    Surface(
                        onClick = { selectedMode = mode },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) tokens.primary else (if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = if (selected) null else BorderStroke(1.dp, tokens.borderSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("arcade_tab_${mode.name.lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) tokens.onPrimary else tokens.muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) tokens.onPrimary else tokens.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            when (selectedMode) {
                ArcadeGameMode.REFLEX -> ReflexGameTab(
                    myName = cleanMyName,
                    currentUserId = currentUserId,
                    arcadeScores = arcadeScores,
                    onRecordReflexScore = onRecordReflexScore,
                    onResetMyReflexScore = onResetMyReflexScore
                )
                ArcadeGameMode.MOST_LIKELY -> MostLikelyGameTab(
                    roster = roster,
                    currentUserId = currentUserId,
                    round = mostLikelyRound,
                    votes = mostLikelyVotes,
                    onCastVote = onCastMostLikelyVote,
                    onUpdateRound = onUpdateMostLikelyRound
                )
                ArcadeGameMode.MATCH -> MemoryMatchGameTab(
                    currentUserId = currentUserId,
                    arcadeScores = arcadeScores,
                    onRecordMatchScore = onRecordMatchScore
                )
            }
        }
    }
}

@Composable
private fun ReflexGameTab(
    myName: String,
    currentUserId: String,
    arcadeScores: List<ArcadeScoreDoc>,
    onRecordReflexScore: (Long) -> Unit,
    onResetMyReflexScore: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf(ReactionPhase.IDLE) }
    var goTimestampNanos by remember { mutableLongStateOf(0L) }
    var lastReactionMs by remember { mutableLongStateOf(0L) }
    var roundRunId by remember { mutableIntStateOf(0) }
    val shakeOffset = remember { Animatable(0f) }

    val myScore = remember(arcadeScores, currentUserId) {
        arcadeScores.firstOrNull { currentUserId.isNotBlank() && it.userId == currentUserId }
    }
    val myBestMs = myScore?.bestReflexMs?.takeIf { it > 0L }
    val leaderboard = remember(arcadeScores) {
        arcadeScores.filter { it.bestReflexMs > 0L }.sortedBy { it.bestReflexMs }
    }

    LaunchedEffect(phase, roundRunId) {
        if (phase == ReactionPhase.WAITING) {
            val waitMs = Random.nextLong(1400L, 3500L)
            delay(waitMs)
            goTimestampNanos = System.nanoTime()
            phase = ReactionPhase.GO
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "reflexPulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseRadius"
    )

    val padColor by animateColorAsState(
        targetValue = when (phase) {
            ReactionPhase.IDLE -> tokens.primary
            ReactionPhase.WAITING -> GoldenAmber
            ReactionPhase.GO -> MintPulse
            ReactionPhase.TOO_EARLY -> SunsetCoral
            ReactionPhase.RESULT -> if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = tween(160),
        label = "padColor"
    )

    val padContentColor = when (phase) {
        ReactionPhase.IDLE -> tokens.onPrimary
        ReactionPhase.WAITING, ReactionPhase.GO, ReactionPhase.TOO_EARLY -> Color(0xFF14161F)
        ReactionPhase.RESULT -> if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSecondaryContainer
    }

    val triggerPadTap: () -> Unit = {
        when (phase) {
            ReactionPhase.IDLE, ReactionPhase.RESULT, ReactionPhase.TOO_EARLY -> {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                roundRunId += 1
                phase = ReactionPhase.WAITING
            }
            ReactionPhase.WAITING -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                phase = ReactionPhase.TOO_EARLY
                scope.launch {
                    listOf(-14f, 14f, -10f, 10f, -5f, 0f).forEach { dx ->
                        shakeOffset.animateTo(dx, tween(38))
                    }
                }
            }
            ReactionPhase.GO -> {
                val elapsedMs = ((System.nanoTime() - goTimestampNanos) / 1_000_000L).coerceAtLeast(1L)
                lastReactionMs = elapsedMs
                onRecordReflexScore(elapsedMs)
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                phase = ReactionPhase.RESULT
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Signed-in player pill (no "Who's tapping?" switcher)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = "Playing as $myName",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            if (myBestMs != null) {
                Text(
                    text = "Best ${myBestMs} ms",
                    style = TabularNumStyle.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.primary
                    )
                )
            }
        }

        // Tactile reaction pad
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .graphicsLayer { translationX = shakeOffset.value }
                .clip(RoundedCornerShape(22.dp))
                .background(padColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = triggerPadTap
                )
                .testTag("reflex_tap_pad")
                .semantics {
                    contentDescription = when (phase) {
                        ReactionPhase.IDLE -> "Start reflex round"
                        ReactionPhase.WAITING -> "Wait for green signal"
                        ReactionPhase.GO -> "Tap now!"
                        ReactionPhase.TOO_EARLY -> "Too early, tap to retry"
                        ReactionPhase.RESULT -> "Result $lastReactionMs milliseconds, tap to play again"
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (phase == ReactionPhase.GO || phase == ReactionPhase.WAITING) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = size.minDimension * 0.48f
                    drawCircle(
                        color = padContentColor.copy(alpha = (1f - pulseRadius) * 0.35f),
                        radius = baseR * pulseRadius,
                        style = Stroke(width = 6f)
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(16.dp)
            ) {
                when (phase) {
                    ReactionPhase.IDLE -> {
                        Text("⚡", fontSize = 36.sp)
                        Text(
                            text = "Tap to Start",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = padContentColor
                        )
                        Text(
                            text = "Wait for green, then tap!",
                            fontSize = 13.sp,
                            color = padContentColor.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center
                        )
                    }
                    ReactionPhase.WAITING -> {
                        Text("👀", fontSize = 36.sp)
                        Text(
                            text = "Hold steady...",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = padContentColor
                        )
                        Text(
                            text = "Don't tap before green",
                            fontSize = 13.sp,
                            color = padContentColor.copy(alpha = 0.8f)
                        )
                    }
                    ReactionPhase.GO -> {
                        Text("💥", fontSize = 40.sp)
                        Text(
                            text = "TAP NOW!",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = padContentColor
                        )
                    }
                    ReactionPhase.TOO_EARLY -> {
                        Text("😅", fontSize = 36.sp)
                        Text(
                            text = "False Start!",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = padContentColor
                        )
                        Text(
                            text = "Tap to try again",
                            fontSize = 13.sp,
                            color = padContentColor.copy(alpha = 0.85f)
                        )
                    }
                    ReactionPhase.RESULT -> {
                        val rank = gradeReactionMs(lastReactionMs)
                        Text(rank.badge, fontSize = 34.sp)
                        Text(
                            text = "${lastReactionMs} ms",
                            style = TabularNumStyle.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = padContentColor
                            )
                        )
                        Text(
                            text = "${rank.label} · Tap to go again",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = padContentColor.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Live crew leaderboard
        if (leaderboard.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, tokens.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Crew Fastest Reflexes",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text
                        )
                        if (myBestMs != null) {
                            OutlinedButton(
                                onClick = {
                                    onResetMyReflexScore()
                                    phase = ReactionPhase.IDLE
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Reset mine", fontSize = 12.sp)
                            }
                        }
                    }
                    leaderboard.forEachIndexed { idx, score ->
                        val medal = when (idx) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> "•"
                        }
                        val isMe = currentUserId.isNotBlank() && score.userId == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$medal ${score.displayName}${if (isMe) " (You)" else ""}",
                                fontSize = 13.sp,
                                fontWeight = if (idx == 0 || isMe) FontWeight.Bold else FontWeight.Medium,
                                color = tokens.text
                            )
                            Text(
                                text = "${score.bestReflexMs} ms",
                                style = TabularNumStyle.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) tokens.primary else tokens.muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MostLikelyGameTab(
    roster: List<String>,
    currentUserId: String,
    round: ArcadeRoundDoc?,
    votes: List<ArcadeVoteDoc>,
    onCastVote: (Int, String) -> Unit,
    onUpdateRound: (Int, Int, Long, Boolean) -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current

    val activeRoundId = round?.roundId ?: 0
    val deckSeed = round?.deckSeed?.takeIf { it > 0L } ?: 1L
    val prompts = remember(deckSeed) { shuffledPrompts(deckSeed) }
    val promptIndex = ((round?.promptIndex ?: 0) % prompts.size + prompts.size) % prompts.size
    val revealed = round?.revealed ?: false

    val roundVotes = remember(votes, activeRoundId) {
        votes.filter { it.roundId == activeRoundId }
    }
    val myVoteTarget = remember(roundVotes, currentUserId) {
        roundVotes.firstOrNull { currentUserId.isNotBlank() && it.userId == currentUserId }?.targetName
    }
    val voteCounts = remember(roundVotes) {
        roundVotes.groupingBy { it.targetName }.eachCount()
    }
    val totalVotes = roundVotes.size
    val winner = resolveVoteWinner(voteCounts)
    val currentPrompt = prompts[promptIndex]

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "PROMPT ${promptIndex + 1} / ${prompts.size} · LIVE CREW",
                    style = TabularNumStyle.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                )
                Text(
                    text = "Who's most likely to $currentPrompt?",
                    fontSize = 18.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        if (!revealed) {
            Text(
                text = if (myVoteTarget != null) {
                    "You voted for $myVoteTarget · $totalVotes voted"
                } else {
                    "Cast your vote · $totalVotes voted so far"
                },
                style = TabularNumStyle.copy(fontSize = 12.sp, color = tokens.muted)
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                roster.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { member ->
                            val isSelected = myVoteTarget == member
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCastVote(activeRoundId, member)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) tokens.primary else tokens.borderSubtle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .testTag("vote_member_${member.lowercase().replace(" ", "_")}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = if (isSelected) "✓ $member" else member,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = if (isSelected) tokens.primary else tokens.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateRound(activeRoundId + 1, (promptIndex + 1) % prompts.size, deckSeed, false)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Skip")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUpdateRound(activeRoundId, promptIndex, deckSeed, true)
                    },
                    enabled = totalVotes > 0,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reveal_votes_button")
                ) {
                    Text("Reveal ($totalVotes)", fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, tokens.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (winner != null) {
                        Text(
                            text = "👑 ${winner.first} takes the crown!",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.primary
                        )
                    }
                    roster.sortedByDescending { voteCounts[it] ?: 0 }.forEach { member ->
                        val count = voteCounts[member] ?: 0
                        val ratio = if (totalVotes > 0) count.toFloat() / totalVotes.toFloat() else 0f
                        val animRatio by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "voteBar"
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = member,
                                    fontSize = 13.sp,
                                    fontWeight = if (winner?.first == member) FontWeight.Bold else FontWeight.Medium,
                                    color = tokens.text
                                )
                                Text(
                                    text = "$count vote${if (count == 1) "" else "s"}",
                                    style = TabularNumStyle.copy(fontSize = 12.sp, color = tokens.muted)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(tokens.borderSubtle)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animRatio.coerceIn(0f, 1f))
                                        .height(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (winner?.first == member) tokens.primary
                                            else tokens.primary.copy(alpha = 0.4f)
                                        )
                                )
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onUpdateRound(activeRoundId + 1, 0, System.currentTimeMillis(), false)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Shuffle")
                }
                Button(
                    onClick = {
                        onUpdateRound(activeRoundId + 1, (promptIndex + 1) % prompts.size, deckSeed, false)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("next_prompt_button")
                ) {
                    Text("Next Prompt", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun MemoryMatchGameTab(
    currentUserId: String,
    arcadeScores: List<ArcadeScoreDoc>,
    onRecordMatchScore: (Int, Int) -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    var deckSeed by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var cards by remember(deckSeed) { mutableStateOf(buildMemoryDeck(deckSeed, pairCount = 6)) }
    var flippedIds by remember(deckSeed) { mutableStateOf<List<Int>>(emptyList()) }
    var moves by remember(deckSeed) { mutableIntStateOf(0) }
    var elapsedSeconds by remember(deckSeed) { mutableIntStateOf(0) }
    var isLocked by remember(deckSeed) { mutableStateOf(false) }

    val allMatched = cards.all { it.isMatched }
    val matchedPairs = cards.count { it.isMatched } / 2
    val matchLeaderboard = remember(arcadeScores) {
        arcadeScores
            .filter { it.bestMatchMoves > 0 }
            .sortedWith(compareBy<ArcadeScoreDoc> { it.bestMatchMoves }.thenBy { it.bestMatchSeconds })
    }

    LaunchedEffect(deckSeed, allMatched) {
        if (allMatched) {
            onRecordMatchScore(moves, elapsedSeconds)
        } else {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1
            }
        }
    }

    val resetGame: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        deckSeed = System.currentTimeMillis()
    }

    val onCardTap: (MemoryCardState) -> Unit = { tapped ->
        if (!isLocked && !tapped.isFaceUp && !tapped.isMatched && flippedIds.size < 2) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val updatedFlipped = flippedIds + tapped.id
            cards = cards.map { if (it.id == tapped.id) it.copy(isFaceUp = true) else it }
            flippedIds = updatedFlipped
            if (updatedFlipped.size == 2) {
                moves += 1
                val first = cards.first { it.id == updatedFlipped[0] }
                val second = cards.first { it.id == updatedFlipped[1] }
                if (first.emoji == second.emoji) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    cards = cards.map {
                        if (it.id in updatedFlipped) it.copy(isMatched = true, isFaceUp = true) else it
                    }
                    flippedIds = emptyList()
                } else {
                    isLocked = true
                    scope.launch {
                        delay(650L)
                        cards = cards.map {
                            if (it.id in updatedFlipped) it.copy(isFaceUp = false) else it
                        }
                        flippedIds = emptyList()
                        isLocked = false
                    }
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pairs $matchedPairs/6",
                    style = TabularNumStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = tokens.text)
                )
                Text(
                    text = "Moves $moves",
                    style = TabularNumStyle.copy(fontSize = 13.sp, color = tokens.muted)
                )
                Text(
                    text = "${elapsedSeconds}s",
                    style = TabularNumStyle.copy(fontSize = 13.sp, color = tokens.muted)
                )
            }
            OutlinedButton(
                onClick = resetGame,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("match_reset_button")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New", fontSize = 12.sp)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cards.chunked(4).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowCards.forEach { card ->
                        val showFront = card.isFaceUp || card.isMatched
                        val rotation by animateFloatAsState(
                            targetValue = if (showFront) 180f else 0f,
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            label = "cardFlip"
                        )
                        val matchScale by animateFloatAsState(
                            targetValue = if (card.isMatched) 0.94f else 1f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "matchScale"
                        )
                        Surface(
                            onClick = { onCardTap(card) },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                card.isMatched -> if (tokens.isSunny) tokens.tileMint.background else MintPulse.copy(alpha = 0.2f)
                                rotation >= 90f -> if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.secondaryContainer
                                else -> tokens.primary
                            },
                            border = if (card.isMatched) BorderStroke(1.5.dp, MintPulse) else null,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(0.92f)
                                .scale(matchScale)
                                .graphicsLayer {
                                    rotationY = rotation
                                    cameraDistance = 12f * density
                                }
                                .testTag("memory_card_${card.id}")
                                .semantics {
                                    contentDescription = if (showFront) "${card.label} card" else "Hidden memory card"
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (rotation >= 90f) {
                                    Text(
                                        text = card.emoji,
                                        fontSize = 28.sp,
                                        modifier = Modifier.graphicsLayer { rotationY = 180f }
                                    )
                                } else {
                                    Text(
                                        text = "?",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        color = tokens.onPrimary.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (allMatched) {
            val stars = calculateMatchStars(moves = moves, pairCount = 6)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (tokens.isSunny) tokens.tileMint.background else MintPulse.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MintPulse),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("match_victory_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Crew Match Complete!",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.text
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(3) { i ->
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (i < stars) GoldenAmber else tokens.borderSubtle,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$moves moves · ${elapsedSeconds}s",
                                style = TabularNumStyle.copy(fontSize = 12.sp, color = tokens.muted)
                            )
                        }
                    }
                    Button(
                        onClick = resetGame,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primary,
                            contentColor = tokens.onPrimary
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Again", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (matchLeaderboard.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, tokens.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Crew Best Match",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text
                    )
                    matchLeaderboard.forEachIndexed { idx, score ->
                        val medal = when (idx) {
                            0 -> "🥇"
                            1 -> "🥈"
                            2 -> "🥉"
                            else -> "•"
                        }
                        val isMe = currentUserId.isNotBlank() && score.userId == currentUserId
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$medal ${score.displayName}${if (isMe) " (You)" else ""}",
                                fontSize = 13.sp,
                                fontWeight = if (idx == 0 || isMe) FontWeight.Bold else FontWeight.Medium,
                                color = tokens.text
                            )
                            Text(
                                text = "${score.bestMatchMoves} moves · ${score.bestMatchSeconds}s",
                                style = TabularNumStyle.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 0) tokens.primary else tokens.muted
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
