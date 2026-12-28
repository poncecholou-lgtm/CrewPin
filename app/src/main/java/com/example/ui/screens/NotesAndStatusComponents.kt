package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import com.example.ui.components.CrewAsyncImage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CrewMessageEntity
import com.example.data.prefs.PresenceStatus
import com.example.ui.CrewMemberPresence
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow

val NOTE_CATEGORIES = listOf("Rant", "Life", "Doing", "Win")
private val QUICK_NOTE_REACTIONS = listOf("🔥", "❤️", "🫂", "😭", "😂")
internal val CREW_REACTION_SECTIONS = listOf(
    "Popular" to listOf("🔥", "👀", "❤️", "😭", "😂", "🫂", "💀", "🫶", "✨", "👏", "🙏", "💯", "🥹", "😡", "🫡", "😴"),
    "Crew & Vibes" to listOf("👍", "👎", "🎉", "🚀", "🤩", "🤝", "☕", "🍜", "🎵", "🏆", "⚡", "🫧", "🌱", "💔", "🤯", "🫠"),
    "Flags & Badges" to listOf("🇵🇭", "🇺🇸", "🇯🇵", "🇰🇷", "🇬🇧", "🇨🇦", "🇲🇽", "🇫🇷", "🇩🇪", "🇵", "🅰️", "🅾️", "🅱️", "🆕", "🆗", "✅")
)
private val QUICK_THOUGHTS = listOf(
    "Need coffee",
    "Cramming",
    "Free to hang",
    "Taking a nap",
    "Busy right now",
    "Offline for a bit"
)

@Composable
fun statusAccentColor(status: PresenceStatus): Color {
    val tokens = CrewTheme.tokens
    return when (status) {
        PresenceStatus.ONLINE -> tokens.onlineDot
        PresenceStatus.STUDYING -> if (tokens.isSunny) tokens.accentText else ElectricSky
        PresenceStatus.BUSY -> tokens.liveCoral
        PresenceStatus.SLEEPING -> if (tokens.isSunny) tokens.accentText else LavenderPop
        PresenceStatus.CHILLING -> tokens.onlineDot
        PresenceStatus.WORKING -> if (tokens.isSunny) tokens.accentText else ElectricSky
        PresenceStatus.GAMING -> if (tokens.isSunny) tokens.accentText else LavenderPop
        PresenceStatus.EATING -> if (tokens.isSunny) tokens.badgeText else GoldenAmber
        PresenceStatus.LISTENING -> if (tokens.isSunny) tokens.statusHomeText else SpotifyGreen
        PresenceStatus.OFFLINE -> tokens.muted
    }
}

fun statusVectorIcon(status: PresenceStatus): ImageVector = when (status) {
    PresenceStatus.ONLINE -> Icons.Rounded.Circle
    PresenceStatus.STUDYING -> Icons.Rounded.MenuBook
    PresenceStatus.BUSY -> Icons.Rounded.DoNotDisturbOn
    PresenceStatus.SLEEPING -> Icons.Rounded.Bedtime
    PresenceStatus.CHILLING -> Icons.Rounded.Weekend
    PresenceStatus.WORKING -> Icons.Rounded.Laptop
    PresenceStatus.GAMING -> Icons.Rounded.SportsEsports
    PresenceStatus.EATING -> Icons.Rounded.Restaurant
    PresenceStatus.LISTENING -> Icons.Rounded.Headphones
    PresenceStatus.OFFLINE -> Icons.Rounded.Circle
}

fun noteCategoryAccent(category: String): Color = when (category.lowercase()) {
    "rant", "vent" -> SunsetCoral
    "life" -> MintPulse
    "doing" -> ElectricSky
    "win" -> GoldenAmber
    else -> LavenderPop
}

fun noteCategoryDisplay(category: String): String = when (category.lowercase()) {
    "rant", "vent" -> "Rant / Vent"
    "life" -> "Life"
    "doing" -> "Doing"
    "win" -> "Win"
    else -> category.ifBlank { "Note" }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ActiveStatusRowBar(
    presences: List<CrewMemberPresence>,
    myName: String,
    onUpdateMyStatus: () -> Unit,
    onReplyToFriendNote: ((friendName: String, replyText: String) -> Unit)? = null,
    onLongClickMember: ((CrewMemberPresence) -> Unit)? = null,
    onViewMemberProfile: ((CrewMemberPresence) -> Unit)? = null,
    resolveAvatarChoice: ((CrewMemberPresence) -> String)? = null,
    resolvePhotoUrl: ((CrewMemberPresence) -> String?)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    var replyingFriend by remember { mutableStateOf<CrewMemberPresence?>(null) }
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) 0f else 180f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "notes_toggle_arrow"
    )
    val ordered = remember(presences, myName) {
        val mine = presences.filter { it.name == myName }
        val others = presences.filterNot { it.name == myName }
        mine + others
    }
    val activeCount = remember(ordered) {
        ordered.count { it.thoughtBubble.isNotBlank() }
    }
    val onlineCount = remember(ordered) {
        ordered.count { it.isActuallyOnline }
    }
    val pulseProgressState = if (reduceMotion || onlineCount == 0) {
        null
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "status_live_pulse")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "status_live_pulse_progress"
        )
    }

    val tokens = CrewTheme.tokens
    val darkDashboardMod = if (!tokens.isSunny) {
        Modifier
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        tokens.card,
                        tokens.background.copy(alpha = 0.92f)
                    )
                )
            )
            .border(1.dp, tokens.borderSubtle, RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth().then(darkDashboardMod)) {
        if (!tokens.isSunny) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { isExpanded = !isExpanded }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("notes_toggle_row"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (onlineCount > 0 && pulseProgressState != null) {
                            val p = pulseProgressState.value
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .graphicsLayer {
                                        scaleX = 0.7f + p * 0.9f
                                        scaleY = 0.7f + p * 0.9f
                                        alpha = (1f - p) * 0.55f
                                    }
                                    .clip(CircleShape)
                                    .background(tokens.onlineDot)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (onlineCount > 0) tokens.onlineDot else tokens.muted)
                        )
                    }
                    Text(
                        text = if (activeCount > 0) "STATUS · $activeCount" else "STATUS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.1.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = tokens.text,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (onlineCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tokens.softAccent,
                            border = BorderStroke(0.75.dp, tokens.onlineDot.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "$onlineCount live",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = tokens.accentText,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (isExpanded) "Hide" else "Show",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = if (isExpanded) "Hide notes" else "Show notes",
                        tint = tokens.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(arrowRotation)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded || tokens.isSunny,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = 0.85f,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeOut(animationSpec = tween(160))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(
                        start = if (tokens.isSunny) 16.dp else 4.dp,
                        end = if (tokens.isSunny) 16.dp else 4.dp,
                        top = if (tokens.isSunny) 4.dp else 6.dp,
                        bottom = if (tokens.isSunny) 12.dp else 6.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(if (tokens.isSunny) 12.dp else 10.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                ordered.forEachIndexed { idx, presence ->
                    val isMe = presence.name == myName
                    val isLastPlayed = presence.isLastPlayed || presence.thoughtBubble.startsWith("Last played:", ignoreCase = true)
                    val isActuallyOnline = presence.isActuallyOnline
                    val hasMusic = presence.thoughtBubble.contains("🎵") ||
                        presence.thoughtBubble.startsWith("Listening now:", ignoreCase = true) ||
                        isLastPlayed ||
                        presence.status == PresenceStatus.LISTENING
                    val accent = when {
                        !isActuallyOnline -> tokens.muted
                        hasMusic && !isLastPlayed -> tokens.primary
                        hasMusic && isLastPlayed -> tokens.border
                        else -> statusAccentColor(presence.status)
                    }
                    val bubbleText = when {
                        presence.thoughtBubble.isNotBlank() -> presence.thoughtBubble
                        isMe -> "Ready for…"
                        else -> presence.status.hint
                    }
                    val isPlaceholder = isMe && presence.thoughtBubble.isBlank()
                    val noteStyle = if (tokens.isSunny) {
                        if (isMe) tokens.noteYellow
                        else tokens.chatNoteStyleForUser(presence.userId, presence.name, idx)
                    } else {
                        if (isMe) tokens.noteMint
                        else tokens.noteStyleForIndex(idx)
                    }
                    val usePastelNote = tokens.isSunny && !isLastPlayed && !isPlaceholder
                    val useDarkTintNote = !tokens.isSunny && !isLastPlayed && !isPlaceholder && isActuallyOnline
                    val targetBubbleBg = when {
                        usePastelNote -> noteStyle.background
                        useDarkTintNote -> noteStyle.background
                        tokens.isSunny -> tokens.card
                        else -> tokens.cardAlt
                    }
                    val targetBubbleBorder = when {
                        hasMusic && !isLastPlayed && !tokens.isSunny && isActuallyOnline -> tokens.primary.copy(alpha = 0.72f)
                        usePastelNote -> Color.Transparent
                        useDarkTintNote -> noteStyle.border
                        isMe && !isPlaceholder && !tokens.isSunny -> accent.copy(alpha = 0.65f)
                        tokens.isSunny -> tokens.border
                        else -> tokens.borderSubtle
                    }
                    val targetBubbleTextColor = when {
                        usePastelNote -> noteStyle.text
                        useDarkTintNote -> noteStyle.text
                        hasMusic && !isLastPlayed && isActuallyOnline -> MaterialTheme.colorScheme.onPrimaryContainer
                        isPlaceholder || isLastPlayed || !isActuallyOnline -> tokens.muted
                        else -> tokens.text
                    }
                    val bubbleBg by animateColorAsState(
                        targetValue = targetBubbleBg,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "status_bubble_bg"
                    )
                    val bubbleBorder by animateColorAsState(
                        targetValue = targetBubbleBorder,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "status_bubble_border"
                    )
                    val bubbleTextColor by animateColorAsState(
                        targetValue = targetBubbleTextColor,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "status_bubble_text"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isActuallyOnline) accent else tokens.muted,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "status_dot_color"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(if (tokens.isSunny) if (isMe) 78.dp else 64.dp else 74.dp)
                            .alpha(if (isLastPlayed) 0.62f else 1f)
                            .minimumInteractiveComponentSize()
                            .then(
                                if (isMe) Modifier.testTag("my_active_status_chip")
                                else Modifier.testTag("member_status_chip_${presence.name}")
                            )
                            .combinedClickable(
                                onClick = {
                                    if (isMe) {
                                        onUpdateMyStatus()
                                    } else if (onReplyToFriendNote != null) {
                                        replyingFriend = presence
                                    }
                                },
                                onLongClick = if (!isMe && onLongClickMember != null) {
                                    { onLongClickMember(presence) }
                                } else null
                            )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(if (tokens.isSunny) 12.dp else 11.dp),
                                color = bubbleBg,
                                border = if (bubbleBorder != Color.Transparent) {
                                    BorderStroke(
                                        width = if (hasMusic || (isMe && !isPlaceholder)) 1.dp else 0.75.dp,
                                        color = bubbleBorder
                                    )
                                } else null,
                                modifier = Modifier.padding(horizontal = if (tokens.isSunny) 0.dp else 1.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(
                                        horizontal = if (tokens.isSunny) 9.dp else 5.dp,
                                        vertical = if (tokens.isSunny) 5.dp else 4.dp
                                    )
                                ) {
                                    if (hasMusic && !presence.artworkUrl.isNullOrBlank()) {
                                        CrewAsyncImage(
                                            model = presence.artworkUrl,
                                            contentDescription = "Album art",
                                            contentScale = ContentScale.Crop,
                                            aspectRatio = 1f,
                                            shape = RoundedCornerShape(4.dp),
                                            showRetryText = false,
                                            compactFallback = true,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    } else if (hasMusic) {
                                        CrewIcon(
                                            name = "listening",
                                            contentDescription = "Listening note",
                                            tint = bubbleTextColor,
                                            size = 12.dp
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = if (hasMusic && bubbleText.startsWith("🎵 ")) bubbleText.removePrefix("🎵 ") else bubbleText,
                                        style = if (tokens.isSunny) {
                                            MaterialTheme.typography.labelSmall.copy(lineHeight = 13.sp)
                                        } else {
                                            MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp
                                            )
                                        },
                                        color = bubbleTextColor,
                                        fontWeight = when {
                                            tokens.isSunny -> FontWeight.Normal
                                            hasMusic && !isLastPlayed -> FontWeight.SemiBold
                                            isPlaceholder -> FontWeight.Normal
                                            else -> FontWeight.Medium
                                        },
                                        maxLines = if (tokens.isSunny) 3 else 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }

                            if (tokens.isSunny) {
                                Spacer(modifier = Modifier.height(5.dp))
                            } else {
                                // Small thought-bubble connector dot bridging bubble to avatar (Midnight only)
                                Box(
                                    modifier = Modifier
                                        .padding(end = 16.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(bubbleBg)
                                        .then(
                                            if (bubbleBorder != Color.Transparent) {
                                                Modifier.border(0.75.dp, bubbleBorder, CircleShape)
                                            } else Modifier
                                        )
                                )
                            }

                            // Circular avatar (46dp) with subtle dark-mode online halo + bottom-right status badge
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (!tokens.isSunny && isActuallyOnline) {
                                                Modifier.border(
                                                    width = 1.5.dp,
                                                    color = dotColor.copy(
                                                        alpha = if (pulseProgressState != null) {
                                                            0.35f + 0.45f * kotlin.math.sin(pulseProgressState.value * Math.PI).toFloat()
                                                        } else 0.55f
                                                    ),
                                                    shape = CircleShape
                                                )
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    EmojiAvatar(
                                        emoji = presence.emoji,
                                        colorIndex = idx % 6,
                                        size = 46.dp,
                                        photoUri = resolvePhotoUrl?.invoke(presence) ?: presence.photoUri,
                                        userId = presence.userId,
                                        displayName = presence.name,
                                        defaultAvatarChoice = resolveAvatarChoice?.invoke(presence).orEmpty()
                                    )
                                }
                                when {
                                    isMe && !hasMusic && isActuallyOnline -> Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(tokens.primary)
                                            .border(2.dp, tokens.card, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CrewIcon(
                                            name = "add",
                                            contentDescription = "Add or edit note",
                                            tint = tokens.onPrimary,
                                            size = 10.dp
                                        )
                                    }
                                    hasMusic && isActuallyOnline -> Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(2.dp, tokens.card, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CrewIcon(
                                            name = "listening",
                                            contentDescription = if (isLastPlayed) "Last played" else "Listening now",
                                            tint = if (isLastPlayed) tokens.text else tokens.onPrimary,
                                            size = 10.dp
                                        )
                                    }
                                    else -> Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(2.dp, if (tokens.isSunny) tokens.background else tokens.card, CircleShape)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = if (isMe) "Your note" else presence.name.substringBefore(" "),
                            style = if (tokens.isSunny) {
                                MaterialTheme.typography.bodySmall
                            } else {
                                MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)
                            },
                            fontWeight = if (!tokens.isSunny && isMe) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (!tokens.isSunny && isMe) tokens.text else tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    val friendToReply = replyingFriend
    if (friendToReply != null && onReplyToFriendNote != null) {
        FriendNoteReplyDialog(
            friend = friendToReply,
            avatarPhotoUri = resolvePhotoUrl?.invoke(friendToReply) ?: friendToReply.photoUri,
            avatarDefaultChoice = resolveAvatarChoice?.invoke(friendToReply).orEmpty(),
            onViewProfile = if (onViewMemberProfile != null) {
                {
                    replyingFriend = null
                    onViewMemberProfile(friendToReply)
                }
            } else null,
            onSendReply = { replyText ->
                onReplyToFriendNote(friendToReply.name, replyText)
                replyingFriend = null
            },
            onDismiss = { replyingFriend = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateStatusDialog(
    currentStatus: PresenceStatus,
    currentThought: String,
    onSave: (PresenceStatus, String) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by remember { mutableStateOf(currentStatus) }
    var thought by remember { mutableStateOf(currentThought) }

    val tokens = CrewTheme.tokens
    val selectedAccent by animateColorAsState(
        targetValue = statusAccentColor(selected),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "dialog_status_accent"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (tokens.isSunny) MaterialTheme.colorScheme.surface else tokens.card,
        title = { Text("Update Your Status", color = tokens.text) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (tokens.isSunny) tokens.cardAlt else tokens.cardAlt,
                    border = BorderStroke(1.dp, selectedAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(selectedAccent.copy(alpha = 0.16f))
                                .border(1.dp, selectedAccent.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = statusVectorIcon(selected),
                                contentDescription = null,
                                tint = selectedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selected.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.text
                            )
                            Text(
                                text = thought.ifBlank { selected.hint },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(selectedAccent)
                        )
                    }
                }
                Text(
                    text = "Let your crew know if you're online, sleeping, studying, busy, or offline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.muted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PresenceStatus.entries.forEach { st ->
                        val chipSelected = selected == st
                        val chipAccent = statusAccentColor(st)
                        FilterChip(
                            selected = chipSelected,
                            onClick = { selected = st },
                            leadingIcon = {
                                Icon(
                                    imageVector = statusVectorIcon(st),
                                    contentDescription = null,
                                    tint = if (chipSelected) chipAccent else tokens.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("status_option_${st.name.lowercase()}")
                        )
                    }
                }
                OutlinedTextField(
                    value = thought,
                    onValueChange = { thought = it.take(120) },
                    label = { Text("What are you up to? (Optional)") },
                    placeholder = { Text(selected.hint) },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_thought_input")
                )
                Text("Quick moods", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QUICK_THOUGHTS.forEach { preset ->
                        FilterChip(
                            selected = thought == preset,
                            onClick = { thought = preset },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(selected, thought) },
                modifier = Modifier.testTag("save_status_button")
            ) {
                Text("Update Status")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NoteRantCard(
    note: CrewMessageEntity,
    authorPresence: CrewMemberPresence?,
    isMe: Boolean,
    avatarPhotoUri: String? = authorPresence?.photoUri,
    avatarDefaultChoice: String = "",
    onOpenAuthor: (() -> Unit)? = null,
    onReact: (String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = note.refLabel.removePrefix("NOTE:").ifBlank { "Life" }
    val status = authorPresence?.status ?: PresenceStatus.ONLINE
    val tokens = CrewTheme.tokens

    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        val catStyle = when (category.lowercase()) {
            "rant", "vent" -> tokens.notePink
            "doing" -> tokens.notePurple
            "win" -> tokens.noteMint
            else -> tokens.noteYellow
        }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens),
            shape = cardShape,
            color = tokens.card
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onOpenAuthor != null) {
                                Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onOpenAuthor)
                            } else Modifier
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EmojiAvatar(
                        emoji = note.senderEmoji,
                        colorIndex = if (isMe) 0 else 2,
                        size = 32.dp,
                        photoUri = avatarPhotoUri,
                        userId = note.userId,
                        displayName = note.senderName,
                        defaultAvatarChoice = avatarDefaultChoice
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isMe) "${note.senderName} (You)" else note.senderName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDateTimeShort(note.createdAtMs)} · ${status.label}",
                            fontSize = 11.sp,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = catStyle.background
                    ) {
                        Text(
                            text = noteCategoryDisplay(category),
                            style = BadgeTextStyle,
                            color = catStyle.text,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = note.content,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = tokens.text
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DiscordReactionBar(
                        reactions = note.reactions,
                        onReact = onReact,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onShare) {
                        CrewIcon(
                            name = "share",
                            contentDescription = "Share note",
                            tint = tokens.muted,
                            size = 18.dp
                        )
                    }
                    IconButton(onClick = onDelete) {
                        CrewIcon(
                            name = "delete",
                            contentDescription = "Delete note",
                            tint = tokens.muted,
                            size = 18.dp
                        )
                    }
                }
            }
        }
        return
    }

    val accent = noteCategoryAccent(category)
    val statusAccent = statusAccentColor(status)

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onOpenAuthor != null) {
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenAuthor)
                        } else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmojiAvatar(
                    emoji = note.senderEmoji,
                    colorIndex = if (isMe) 0 else 2,
                    size = 32.dp,
                    photoUri = avatarPhotoUri,
                    userId = note.userId,
                    displayName = note.senderName,
                    defaultAvatarChoice = avatarDefaultChoice
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isMe) "${note.senderName} (You)" else note.senderName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TagPill(status.label, statusAccent)
                    }
                    Text(
                        text = formatDateTimeShort(note.createdAtMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TagPill(noteCategoryDisplay(category), accent)
            }

            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiscordReactionBar(
                    reactions = note.reactions,
                    onReact = onReact,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete note",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiscordReactionBar(
    reactions: List<String>,
    onReact: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPicker by remember { mutableStateOf(false) }
    val reactionCounts = remember(reactions) {
        val counts = LinkedHashMap<String, Int>()
        reactions.forEach { emoji ->
            counts[emoji] = (counts[emoji] ?: 0) + 1
        }
        counts
    }

    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vault_reaction_bar"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (reactionCounts.isEmpty()) {
            QUICK_NOTE_REACTIONS.take(3).forEach { emoji ->
                DiscordReactionChip(
                    emoji = emoji,
                    count = null,
                    active = false,
                    onClick = { onReact(emoji) }
                )
            }
        } else {
            reactionCounts.forEach { (emoji, count) ->
                DiscordReactionChip(
                    emoji = emoji,
                    count = count,
                    active = true,
                    onClick = { onReact(emoji) },
                    modifier = Modifier.testTag("vault_reaction_chip_$emoji")
                )
            }
        }

        // Trailing Discord-style Add Reaction button
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("vault_add_reaction_button")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AddReaction,
                    contentDescription = "Add reaction",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    if (showPicker) {
        VaultReactionPickerDialog(
            activeReactions = reactionCounts.keys,
            onToggleReaction = onReact,
            onDismiss = { showPicker = false }
        )
    }
}

@Composable
private fun DiscordReactionChip(
    emoji: String,
    count: Int?,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) {
        DiscordBlurple.copy(alpha = 0.22f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (active) {
        DiscordBlurple
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val countColor = if (active) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = bgColor,
        border = BorderStroke(if (active) 1.25.dp else 1.dp, borderColor),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = emoji, fontSize = 13.5.sp)
            if (count != null) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = countColor,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VaultReactionPickerDialog(
    activeReactions: Set<String>,
    onToggleReaction: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("vault_reaction_picker_dialog"),
        title = { Text("Add Reaction") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CREW_REACTION_SECTIONS.forEach { (sectionTitle, emojis) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            emojis.forEach { emoji ->
                                val isActive = emoji in activeReactions
                                Surface(
                                    onClick = { onToggleReaction(emoji) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isActive) {
                                        DiscordBlurple.copy(alpha = 0.24f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(
                                        width = if (isActive) 1.25.dp else 1.dp,
                                        color = if (isActive) DiscordBlurple else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = emoji, fontSize = 18.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("vault_reaction_picker_done")
            ) {
                Text("Done")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PostNoteRantDialog(
    members: List<String>,
    defaultAuthor: String,
    onPost: (category: String, content: String, author: String) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf("Rant") }
    var content by remember { mutableStateOf("") }
    var author by remember(defaultAuthor) { mutableStateOf(defaultAuthor) }

    val hint = when (category) {
        "Rant" -> "Let it all out — traffic, work, school, annoying stuff…"
        "Life" -> "How's life going lately? Any big or tiny updates?"
        "Doing" -> "What are you up to right now?"
        "Vent" -> "Need to get something off your chest with the crew?"
        else -> "Share a win or good news today!"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post Note or Rant") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("What kind of update is this?", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NOTE_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(noteCategoryDisplay(cat)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(950) },
                    label = { Text("Your note") },
                    placeholder = { Text(hint) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_content_input")
                )
                if (members.size > 1) {
                    Text("Posting as", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        members.forEach { m ->
                            FilterChip(
                                selected = author == m,
                                onClick = { author = m },
                                label = { Text(m) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPost(category, content, author) },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("submit_note_button")
            ) {
                Text("Post to Crew")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
