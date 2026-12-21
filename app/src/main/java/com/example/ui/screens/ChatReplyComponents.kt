package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CrewMessageEntity
import com.example.data.media.ChatMediaHelper
import com.example.data.media.ChatMediaType
import com.example.data.media.parseChatAttachment
import com.example.ui.theme.CrewTheme
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Produces a concise one-line preview label for quoted replies across text and media messages.
 */
fun buildReplyPreviewText(message: CrewMessageEntity): String {
    val attachment = parseChatAttachment(message)
    val raw = when (attachment?.type) {
        ChatMediaType.IMAGE -> if (attachment.uriString.lowercase().contains(".gif")) "GIF" else "Photo"
        ChatMediaType.CAMERA -> "Camera photo"
        ChatMediaType.VOICE -> if (attachment.durationSec > 0) {
            "Voice message (${ChatMediaHelper.formatDuration(attachment.durationSec)})"
        } else {
            "Voice message"
        }
        ChatMediaType.FILE -> attachment.label.ifBlank { "File" }
        null -> message.content.replace('\n', ' ').replace(Regex("\\s+"), " ").trim()
    }
    return raw.ifBlank { "Message" }.take(120)
}

/**
 * Wraps a chat message row with a smooth left-swipe gesture that triggers reply.
 * Only horizontal leftward drags move the row so LazyColumn vertical scrolling stays effortless.
 */
@Composable
fun SwipeToReplyContainer(
    messageId: String,
    enabled: Boolean = true,
    onSwipeReply: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val tokens = CrewTheme.tokens
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val triggerThresholdPx = with(density) { 56.dp.toPx() }
    val maxSwipePx = with(density) { 84.dp.toPx() }
    val offsetX = remember(messageId) { Animatable(0f) }
    var crossedThreshold by remember(messageId) { mutableStateOf(false) }

    val progress = (abs(offsetX.value) / triggerThresholdPx).coerceIn(0f, 1f)
    val reachedThreshold = abs(offsetX.value) >= triggerThresholdPx

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (enabled) {
                    customActions = listOf(
                        CustomAccessibilityAction("Reply") {
                            onSwipeReply()
                            true
                        }
                    )
                }
            }
            .then(
                if (enabled) {
                    Modifier.pointerInput(messageId) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val shouldTrigger = abs(offsetX.value) >= triggerThresholdPx
                                crossedThreshold = false
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                                if (shouldTrigger) {
                                    onSwipeReply()
                                }
                            },
                            onDragCancel = {
                                crossedThreshold = false
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium
                                        )
                                    )
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                val current = offsetX.value
                                // Only track leftward drags or returning back to zero from a left drag
                                if (dragAmount < 0f || current < 0f) {
                                    change.consume()
                                    val resistance = if (abs(current) > triggerThresholdPx) 0.42f else 0.85f
                                    val next = (current + dragAmount * resistance).coerceIn(-maxSwipePx, 0f)
                                    val nowCrossed = abs(next) >= triggerThresholdPx
                                    if (nowCrossed && !crossedThreshold) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    crossedThreshold = nowCrossed
                                    scope.launch {
                                        offsetX.snapTo(next)
                                    }
                                }
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        if (offsetX.value < -2f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 8.dp)
                    .graphicsLayer {
                        val scale = 0.65f + (progress * 0.4f)
                        scaleX = scale
                        scaleY = scale
                    }
                    .alpha(progress)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (reachedThreshold) tokens.softAccent else tokens.card)
                    .testTag("swipe_reply_indicator_$messageId"),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = "reply",
                    contentDescription = "Release to reply",
                    tint = if (reachedThreshold) tokens.primary else tokens.muted,
                    size = 18.dp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
        ) {
            content()
        }
    }
}

/**
 * Compact banner shown right above the chat composer when replying to a message.
 */
@Composable
fun ComposerReplyPreviewBanner(
    replyingTo: CrewMessageEntity,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val previewText = remember(replyingTo.id, replyingTo.content, replyingTo.refLabel) {
        buildReplyPreviewText(replyingTo)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, tokens.border),
        modifier = modifier
            .fillMaxWidth()
            .testTag("composer_reply_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(tokens.primary)
            )
            CrewIcon(
                name = "reply",
                contentDescription = null,
                tint = tokens.accentText,
                size = 16.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = "Replying to ${replyingTo.senderName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.accentText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onCancel)
                    .testTag("composer_reply_cancel"),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = "close",
                    contentDescription = "Cancel reply",
                    tint = tokens.muted,
                    size = 18.dp
                )
            }
        }
    }
}

/**
 * Tappable quoted reply reference rendered inside a Sunny bubble or above a media card.
 */
@Composable
fun SunnyQuotedReplyBlock(
    messageId: String,
    senderName: String,
    previewText: String,
    isOnPrimaryBubble: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val containerColor = if (isOnPrimaryBubble) {
        tokens.onPrimary.copy(alpha = 0.16f)
    } else {
        tokens.softAccent
    }
    val barColor = if (isOnPrimaryBubble) {
        tokens.onPrimary.copy(alpha = 0.9f)
    } else {
        tokens.primary
    }
    val senderColor = if (isOnPrimaryBubble) tokens.onPrimary else tokens.accentText
    val previewColor = if (isOnPrimaryBubble) tokens.onPrimary.copy(alpha = 0.85f) else tokens.muted

    Row(
        modifier = modifier
            .widthIn(min = 120.dp, max = 248.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .clickable(onClick = onClick)
            .height(IntrinsicSize.Min)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .testTag("chat_reply_quote_$messageId"),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(2.5.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(barColor)
        )
        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = senderName.ifBlank { "Message" },
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Bold,
                color = senderColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = previewText.ifBlank { "Original message" },
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = previewColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact Discord-style reply indicator rendered above a Midnight message row.
 */
@Composable
fun MidnightQuotedReplyRow(
    messageId: String,
    senderName: String,
    previewText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(start = 26.dp, end = 12.dp, top = 4.dp, bottom = 0.dp)
            .testTag("chat_reply_quote_$messageId"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CrewIcon(
            name = "reply",
            contentDescription = null,
            tint = tokens.muted,
            size = 14.dp
        )
        Text(
            text = senderName.ifBlank { "Message" },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.accentText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = previewText.ifBlank { "Original message" },
            style = MaterialTheme.typography.labelSmall,
            color = tokens.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
