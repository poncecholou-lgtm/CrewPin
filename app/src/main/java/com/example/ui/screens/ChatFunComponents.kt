package com.example.ui.screens

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.PollEntity
import com.example.ui.theme.CrewPalette
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.MintPulse
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

fun triggerDeviceBuzz(context: Context) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            val pattern = longArrayOf(0L, 140L, 70L, 140L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, -1)
            }
        }
    }
}

/**
 * One-shot floating emoji pop overlay across chat screen (respects reduced motion).
 */
@Composable
fun EmojiBurstOverlay(
    emojis: List<String>,
    burstKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (emojis.isEmpty() || burstKey <= 0) return
    val context = LocalContext.current
    val animationsEnabled = remember {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        }.getOrDefault(true)
    }
    if (!animationsEnabled) {
        LaunchedEffect(burstKey) { onFinished() }
        return
    }

    val progress = remember(burstKey) { Animatable(0f) }
    val particles = remember(burstKey, emojis) {
        val rng = Random(burstKey.toLong())
        List(14) { i ->
            BurstParticle(
                emoji = emojis[i % emojis.size],
                xFraction = 0.08f + rng.nextFloat() * 0.84f,
                speed = 0.72f + rng.nextFloat() * 0.45f,
                driftAmp = 14f + rng.nextFloat() * 22f,
                phase = rng.nextFloat() * 6.28f,
                sizeSp = 24 + rng.nextInt(14)
            )
        }
    }

    LaunchedEffect(burstKey) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val t = progress.value
        particles.forEach { p ->
            val pT = (t * p.speed).coerceIn(0f, 1f)
            val y = hPx * (0.88f - pT * 0.78f)
            val x = wPx * p.xFraction + sin(pT * 5f + p.phase) * p.driftAmp
            val alpha = when {
                pT < 0.15f -> pT / 0.15f
                pT > 0.72f -> (1f - pT) / 0.28f
                else -> 1f
            }.coerceIn(0f, 1f)
            val scale = when {
                pT < 0.18f -> 0.5f + (pT / 0.18f) * 0.7f
                else -> 1.2f - pT * 0.25f
            }
            Text(
                text = p.emoji,
                fontSize = p.sizeSp.sp,
                modifier = Modifier
                    .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                    .scale(scale)
                    .alpha(alpha)
            )
        }
    }
}

private data class BurstParticle(
    val emoji: String,
    val xFraction: Float,
    val speed: Float,
    val driftAmp: Float,
    val phase: Float,
    val sizeSp: Int
)

/**
 * Spoiler / hidden confession text block — stays covered until tapped.
 */
@Composable
fun SpoilerMessageBlock(
    text: String,
    messageId: String,
    textColor: Color,
    maskBg: Color,
    maskText: Color,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var revealed by remember(messageId) { mutableStateOf(false) }
    AnimatedContent(
        targetState = revealed,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "spoilerReveal",
        modifier = modifier
    ) { isShown ->
        if (isShown) {
            Column(
                modifier = Modifier
                    .clickable { revealed = false }
                    .testTag("spoiler_revealed_$messageId"),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = textColor.copy(alpha = 0.6f),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = "Tap to hide",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = textColor.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    revealed = true
                },
                shape = RoundedCornerShape(10.dp),
                color = maskBg,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("spoiler_mask_$messageId")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = "Hidden message",
                        tint = maskText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Hidden message · tap to reveal",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = maskText
                    )
                }
            }
        }
    }
}

/**
 * Compact Buzz poke card rendered in chat.
 */
@Composable
fun BuzzMessageCard(
    text: String,
    isTargetedAtMe: Boolean,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val accent = if (isTargetedAtMe) tokens.primary else tokens.accentText
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isTargetedAtMe) tokens.softAccent else tokens.cardAlt,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = "Buzz",
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = tokens.text
            )
        }
    }
}

/**
 * Inline live two-choice "This or That" voting card backed by Firestore `polls`.
 */
@Composable
fun ThisOrThatChatCard(
    poll: PollEntity?,
    fallbackText: String,
    onVote: (PollEntity, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    val options = poll?.options?.take(2).orEmpty()
    val counts = poll?.safeVoteCounts ?: listOf(0, 0)
    val total = counts.take(2).sum()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.card,
        border = BorderStroke(1.dp, tokens.borderSubtle),
        modifier = modifier.fillMaxWidth(0.92f)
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
                Text(
                    text = "THIS OR THAT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentText
                )
                if (poll != null) {
                    Text(
                        text = "$total vote${if (total == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = tokens.muted
                    )
                }
            }
            if (poll == null || options.size < 2) {
                Text(
                    text = fallbackText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.text
                )
            } else {
                options.forEachIndexed { idx, label ->
                    val count = counts.getOrElse(idx) { 0 }
                    val ratio = if (total > 0) count.toFloat() / total.toFloat() else 0f
                    val pct = (ratio * 100f).roundToInt()
                    val animRatio by animateFloatAsState(
                        targetValue = ratio,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "totBar"
                    )
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVote(poll, idx)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.cardAlt,
                        border = BorderStroke(1.dp, tokens.borderSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("tot_option_${poll.id}_$idx")
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animRatio.coerceIn(0f, 1f))
                                    .fillMaxSize()
                                    .background(tokens.primary.copy(alpha = 0.22f))
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = tokens.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (total > 0) {
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentText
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

/**
 * Compact inline Chess card inside chat with live status & mini-board preview.
 */
@Composable
fun ChatChessCard(
    game: ChessGameState,
    myUid: String,
    onOpenBoard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val lightSq = if (tokens.isSunny) Color(0xFFF3ECDC) else Color(0xFF334155)
    val darkSq = if (tokens.isSunny) Color(0xFF8AA889) else Color(0xFF1E293B)
    val statusLine = when (game.status) {
        ChessStatus.CHECKMATE -> "Checkmate · ${game.winnerName} wins!"
        ChessStatus.RESIGNED -> "${game.winnerName} wins (resigned)"
        ChessStatus.STALEMATE -> "Stalemate · Draw"
        ChessStatus.CHECK -> "Check! ${game.playerLabel(game.turn)}'s turn"
        ChessStatus.PLAYING -> if (game.moveCount == 0) {
            "New game · ${game.whiteName} starts"
        } else {
            "${game.lastMoveLabel} · ${game.playerLabel(game.turn)}'s turn"
        }
    }
    val isMyTurn = !game.isFinished() && (
        (game.turn == ChessColor.WHITE && game.whiteUid == myUid) ||
            (game.turn == ChessColor.BLACK && (game.blackUid.isBlank() && game.whiteUid != myUid || game.blackUid == myUid))
        )

    Surface(
        onClick = onOpenBoard,
        shape = RoundedCornerShape(14.dp),
        color = tokens.card,
        border = BorderStroke(
            1.dp,
            if (isMyTurn) tokens.primary else tokens.borderSubtle
        ),
        modifier = modifier
            .fillMaxWidth(0.92f)
            .testTag("chat_chess_card_${game.gameId}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tiny 8x8 live board preview
            Column(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(0.75.dp, tokens.borderSubtle, RoundedCornerShape(6.dp))
            ) {
                for (r in 0..7) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        for (c in 0..7) {
                            val idx = r * 8 + c
                            val isLast = idx == game.lastFrom || idx == game.lastTo
                            val sqColor = when {
                                isLast -> tokens.primary.copy(alpha = 0.55f)
                                (r + c) % 2 == 0 -> lightSq
                                else -> darkSq
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(sqColor)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "♟ Chess · ${game.whiteName} vs ${game.blackName.ifBlank { "Crew" }}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (game.status == ChessStatus.CHECK || isMyTurn) tokens.accentText else tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isMyTurn) tokens.primary else tokens.softAccent
            ) {
                Text(
                    text = if (game.isFinished()) "View" else if (isMyTurn) "Play" else "Open",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isMyTurn) tokens.onPrimary else tokens.accentText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Full interactive live 8x8 chess board dialog.
 */
@Composable
fun ChatChessDialog(
    game: ChessGameState,
    myUid: String,
    myName: String,
    onMove: (ChessGameState) -> Unit,
    onResign: (ChessGameState) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    var selectedSquare by remember(game.moveCount, game.gameId) { mutableStateOf<Int?>(null) }

    val amWhite = myUid.isNotBlank() && game.whiteUid == myUid
    val amBlack = myUid.isNotBlank() && game.blackUid == myUid
    val canJoinAsBlack = myUid.isNotBlank() && !amWhite && game.blackUid.isBlank()
    val myColor = when {
        amWhite -> ChessColor.WHITE
        amBlack || canJoinAsBlack -> ChessColor.BLACK
        else -> null
    }
    val canMoveNow = !game.isFinished() && myColor == game.turn
    val legalTargets = remember(selectedSquare, game.board, game.turn) {
        val from = selectedSquare ?: return@remember emptyList()
        legalChessMoves(game.board, from, game.turn)
    }

    val lightSq = if (tokens.isSunny) Color(0xFFF3ECDC) else Color(0xFF334155)
    val darkSq = if (tokens.isSunny) Color(0xFF8AA889) else Color(0xFF1F2D3D)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tokens.card,
            border = BorderStroke(1.dp, tokens.borderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("chat_chess_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Crew Chess",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text
                        )
                        Text(
                            text = "♙ ${game.whiteName}  vs  ♟ ${game.blackName.ifBlank { "Open seat" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close chess", tint = tokens.muted)
                    }
                }

                // Status banner
                val bannerText = when (game.status) {
                    ChessStatus.CHECKMATE -> "Checkmate! ${game.winnerName} wins."
                    ChessStatus.RESIGNED -> "${game.winnerName} wins by resignation."
                    ChessStatus.STALEMATE -> "Stalemate — it's a draw."
                    ChessStatus.CHECK -> if (canMoveNow) "Check! Your turn (${game.turn.name.lowercase()})" else "Check! Waiting for ${game.playerLabel(game.turn)}"
                    ChessStatus.PLAYING -> when {
                        canMoveNow && canJoinAsBlack -> "Your turn — move a black piece to join!"
                        canMoveNow -> "Your turn (${game.turn.name.lowercase()})"
                        else -> "Waiting for ${game.playerLabel(game.turn)} (${game.turn.name.lowercase()})"
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (game.status == ChessStatus.CHECK || game.status == ChessStatus.CHECKMATE) {
                        MaterialTheme.colorScheme.errorContainer
                    } else tokens.softAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (game.status == ChessStatus.CHECK || game.status == ChessStatus.CHECKMATE) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else tokens.accentText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }

                // 8x8 Interactive Board (flipped if playing Black so your pieces are on bottom)
                val flip = myColor == ChessColor.BLACK
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, tokens.borderSubtle, RoundedCornerShape(10.dp))
                ) {
                    for (viewRow in 0..7) {
                        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            for (viewCol in 0..7) {
                                val r = if (flip) 7 - viewRow else viewRow
                                val c = if (flip) 7 - viewCol else viewCol
                                val idx = r * 8 + c
                                val piece = game.board[idx]
                                val pieceCol = chessPieceColor(piece)
                                val isSelected = selectedSquare == idx
                                val isTarget = idx in legalTargets
                                val isLastMove = idx == game.lastFrom || idx == game.lastTo
                                val sqBg = when {
                                    isSelected -> tokens.primary.copy(alpha = 0.65f)
                                    isLastMove -> tokens.primary.copy(alpha = 0.30f)
                                    (r + c) % 2 == 0 -> lightSq
                                    else -> darkSq
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(sqBg)
                                        .clickable(enabled = canMoveNow) {
                                            val from = selectedSquare
                                            if (from != null && idx in legalTargets) {
                                                val next = applyChessMove(game, from, idx, myUid, myName)
                                                if (next != null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    selectedSquare = null
                                                    onMove(next)
                                                }
                                            } else if (pieceCol == game.turn) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedSquare = if (selectedSquare == idx) null else idx
                                            } else {
                                                selectedSquare = null
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (piece != '.') {
                                        Text(
                                            text = chessPieceGlyph(piece),
                                            fontSize = 26.sp,
                                            color = if (pieceCol == ChessColor.WHITE) Color(0xFFFFFBF2) else Color(0xFF111827)
                                        )
                                    }
                                    if (isTarget) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (piece == '.') 12.dp else 30.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (piece == '.') {
                                                        Modifier.background(Color(0x88111827))
                                                    } else {
                                                        Modifier.border(2.5.dp, Color(0xCC111827), CircleShape)
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!game.isFinished() && myColor != null && (amWhite || amBlack)) {
                        OutlinedButton(
                            onClick = { onResign(resignChessGame(game, myColor)) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Resign")
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primary,
                            contentColor = tokens.onPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

@Composable
fun BuzzPickerDialog(
    memberNames: List<String>,
    myName: String,
    onBuzz: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val others = remember(memberNames, myName) {
        memberNames.map { it.trim() }.filter { it.isNotBlank() && !it.equals(myName.trim(), ignoreCase = true) }.distinct()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Buzz a friend ⚡") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Their phone will vibrate if they have CrewPin open.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrewTheme.tokens.muted
                )
                Button(
                    onClick = { onBuzz(BUZZ_ALL_TARGET); onDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Buzz whole crew")
                }
                others.forEach { name ->
                    OutlinedButton(
                        onClick = { onBuzz(name); onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Buzz $name")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun ThisOrThatDialog(
    onPost: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var optionA by remember { mutableStateOf("") }
    var optionB by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("This or That") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = optionA,
                    onValueChange = { optionA = it.take(60) },
                    label = { Text("Choice A") },
                    placeholder = { Text("e.g. Ramen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tot_input_a")
                )
                OutlinedTextField(
                    value = optionB,
                    onValueChange = { optionB = it.take(60) },
                    label = { Text("Choice B") },
                    placeholder = { Text("e.g. Pizza") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("tot_input_b")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onPost(optionA.trim(), optionB.trim()); onDismiss() },
                enabled = optionA.isNotBlank() && optionB.isNotBlank(),
                modifier = Modifier.testTag("tot_post_button")
            ) {
                Text("Post")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun CrewChatThemeDialog(
    crewName: String,
    activeThemeId: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Chat color · $crewName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Pick a light tint just for this crew — no heavy wallpapers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
                CREW_CHAT_THEMES.forEach { opt ->
                    val selected = opt.id == activeThemeId
                    Surface(
                        onClick = { onSelect(opt.id); onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) tokens.softAccent else tokens.cardAlt,
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) tokens.primary else tokens.borderSubtle),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(opt.swatch)
                                    .border(1.dp, tokens.borderSubtle, CircleShape)
                            )
                            Text(
                                text = opt.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = tokens.text,
                                modifier = Modifier.weight(1f)
                            )
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = tokens.primary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

/**
 * Floating `@mention` autocomplete card displayed above the chat composer when typing `@`.
 */
@Composable
fun MentionAutocompletePopup(
    candidates: List<MentionCandidate>,
    onSelect: (MentionCandidate) -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = if (tokens.isSunny) 2.dp else 4.dp,
        border = BorderStroke(1.dp, tokens.borderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_mention_popup")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 184.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "MENTION CREW",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.7.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = tokens.muted
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("chat_mention_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss mention suggestions",
                        tint = tokens.muted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            candidates.forEach { member ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(member)
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("mention_option_${member.name}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        EmojiAvatar(
                            emoji = member.emoji,
                            colorIndex = (member.name.hashCode() and 0x7fffffff) % CrewPalette.size,
                            size = 30.dp,
                            photoUri = member.photoUrl,
                            userId = member.userId,
                            displayName = member.name,
                            defaultAvatarChoice = member.avatarChoice
                        )
                        if (member.isOnline) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(MintPulse)
                                    .border(1.5.dp, tokens.card, CircleShape)
                            )
                        }
                    }
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (member.isSelf) {
                        Text(
                            text = "you",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.muted
                        )
                    } else if (member.isOnline) {
                        Text(
                            text = "online",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintPulse
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.softAccent
                    ) {
                        Text(
                            text = "@${member.name}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}

fun formatMessageWithMentions(
    text: String,
    memberNames: List<String>,
    myName: String,
    mentionColor: Color,
    selfMentionColor: Color,
    selfMentionBg: Color,
    underlineOnly: Boolean = false
): AnnotatedString {
    val spans = findMentionSpans(text, memberNames)
    if (spans.isEmpty()) return AnnotatedString(text)
    val cleanMyName = myName.trim()
    return buildAnnotatedString {
        append(text)
        spans.forEach { range ->
            val mentionedName = text.substring(range.first + 1, range.last + 1)
            val isSelfMention = cleanMyName.isNotEmpty() &&
                mentionedName.equals(cleanMyName, ignoreCase = true)
            val style = when {
                underlineOnly -> SpanStyle(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                )
                isSelfMention -> SpanStyle(
                    color = selfMentionColor,
                    background = selfMentionBg,
                    fontWeight = FontWeight.Bold
                )
                else -> SpanStyle(
                    color = mentionColor,
                    fontWeight = FontWeight.Bold
                )
            }
            addStyle(style, start = range.first, end = range.last + 1)
        }
    }
}

