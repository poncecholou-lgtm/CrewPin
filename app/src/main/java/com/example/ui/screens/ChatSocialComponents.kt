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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CrewMessageEntity
import com.example.data.local.TypingStatusDoc
import com.example.ui.theme.CrewTheme

@Composable
fun PinnedMessagesBanner(
    pinnedMessages: List<CrewMessageEntity>,
    currentIndex: Int,
    onCycleNext: () -> Unit,
    onJumpToMessage: (CrewMessageEntity) -> Unit,
    onUnpin: (CrewMessageEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (pinnedMessages.isEmpty()) return
    val tokens = CrewTheme.tokens
    val safeIndex = currentIndex.coerceIn(0, pinnedMessages.lastIndex)
    val active = pinnedMessages[safeIndex]
    val preview = buildReplyPreviewText(active)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = tokens.card,
        border = BorderStroke(1.dp, tokens.borderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("chat_pinned_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onJumpToMessage(active) }
                .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.softAccent),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = "pin-message",
                    contentDescription = null,
                    tint = tokens.accentText,
                    size = 15.dp
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val countSuffix = if (pinnedMessages.size > 1) " · ${safeIndex + 1}/${pinnedMessages.size}" else ""
                Text(
                    text = "Pinned by ${active.pinnedBy?.takeIf { it.isNotBlank() } ?: active.senderName}$countSuffix",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preview,
                    fontSize = 12.sp,
                    color = tokens.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (pinnedMessages.size > 1) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCycleNext)
                        .testTag("chat_pinned_cycle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    CrewIcon(
                        name = "chevron-down",
                        contentDescription = "Next pinned message",
                        tint = tokens.muted,
                        size = 16.dp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onUnpin(active) }
                    .testTag("chat_pinned_unpin_button"),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = "close",
                    contentDescription = "Unpin message",
                    tint = tokens.muted,
                    size = 16.dp
                )
            }
        }
    }
}

@Composable
fun LiveTypingIndicatorBar(
    typingUsers: List<TypingStatusDoc>,
    modifier: Modifier = Modifier
) {
    if (typingUsers.isEmpty()) return
    val tokens = CrewTheme.tokens
    val reduceMotion = rememberReduceMotion()
    val namesLabel = when (typingUsers.size) {
        1 -> "${typingUsers[0].displayName} is typing..."
        2 -> "${typingUsers[0].displayName} & ${typingUsers[1].displayName} are typing..."
        else -> "${typingUsers[0].displayName}, ${typingUsers[1].displayName} & ${typingUsers.size - 2} other are typing..."
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .testTag("chat_typing_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (reduceMotion) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(tokens.primary.copy(alpha = 0.75f))
                    )
                }
            }
        } else {
            val infinite = rememberInfiniteTransition(label = "typing_dots")
            val phase by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "typing_phase"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { idx ->
                    val dist = kotlin.math.abs(phase - idx.toFloat()).coerceAtMost(1f)
                    val dotAlpha = 0.35f + (1f - dist) * 0.65f
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(tokens.primary)
                    )
                }
            }
        }
        Text(
            text = namesLabel,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = tokens.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
