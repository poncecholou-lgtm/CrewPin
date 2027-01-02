package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.CrewPalette
import com.example.ui.theme.CrewTheme
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

fun formatDateShort(ms: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(ms))

fun formatDateFull(ms: Long): String =
    SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(ms))

fun formatDateTimeShort(ms: Long): String =
    SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(ms))

fun formatDateTimeCompact(ms: Long): String =
    SimpleDateFormat("MM/dd/yyyy h:mm a", Locale.getDefault()).format(Date(ms))

fun formatTimeOnly(ms: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))

fun isSameCalendarDay(ms1: Long, ms2: Long): Boolean {
    val c1 = java.util.Calendar.getInstance().apply { timeInMillis = ms1 }
    val c2 = java.util.Calendar.getInstance().apply { timeInMillis = ms2 }
    return c1.get(java.util.Calendar.YEAR) == c2.get(java.util.Calendar.YEAR) &&
        c1.get(java.util.Calendar.DAY_OF_YEAR) == c2.get(java.util.Calendar.DAY_OF_YEAR)
}

fun isAtLeastTwoWeeksAgo(ms: Long, nowMs: Long = System.currentTimeMillis()): Boolean =
    ms > 0L && (nowMs - ms) >= TimeUnit.DAYS.toMillis(14)

fun formatRemaining(targetMs: Long): String {
    val diff = targetMs - System.currentTimeMillis()
    if (diff <= 0L) return "Ready now!"
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
    val mins = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return when {
        days >= 1L -> "${days}d ${hours}h left"
        hours >= 1L -> "${hours}h ${mins}m left"
        else -> "${mins.coerceAtLeast(1)}m left"
    }
}

fun formatMoney(amount: Double, symbol: String): String =
    "$symbol${String.format(Locale.US, "%.2f", amount)}"

@Composable
fun EmojiAvatar(
    emoji: String,
    colorIndex: Int = 0,
    size: Dp = 42.dp,
    photoUri: String? = null,
    userId: String = "",
    displayName: String = "",
    defaultAvatarChoice: String = "",
    isSquareProfile: Boolean = false,
    showEmojiOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    val avatar = resolveDefaultAvatar(
        userId = userId,
        fallbackName = displayName.ifBlank { "$emoji:$colorIndex" },
        preferred = defaultAvatarChoice
    )
    val accent = CrewPalette[colorIndex.coerceIn(0, CrewPalette.lastIndex)]
    val shape = if (isSquareProfile) RoundedCornerShape(size * 0.28f) else CircleShape
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(
                if (showEmojiOnly) {
                    Modifier
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.5.dp, accent.copy(alpha = 0.65f), shape)
                } else if (!com.example.ui.theme.CrewTheme.tokens.isSunny) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        when {
            !photoUri.isNullOrBlank() -> {
                CrewAsyncImage(
                    model = photoUri,
                    contentDescription = "Profile photo",
                    contentScale = ContentScale.Crop,
                    aspectRatio = 1f,
                    shape = shape,
                    showRetryText = false,
                    compactFallback = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            showEmojiOnly -> {
                Text(text = emoji, fontSize = androidx.compose.ui.unit.TextUnit(size.value * 0.48f, androidx.compose.ui.unit.TextUnitType.Sp))
            }
            else -> {
                val resId = if (isSquareProfile) avatar.squareRes else avatar.roundRes
                Image(
                    painter = painterResource(id = resId),
                    contentDescription = "${avatar.label} default avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun TagPill(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            maxLines = 1
        )
    }
}

/** Shared pill chip used across filters, tabs, and option pickers. */
@Composable
fun CrewChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val tokens = CrewTheme.tokens
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (selected) tokens.softAccent else tokens.card,
        border = BorderStroke(1.dp, if (selected) tokens.primary else tokens.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) tokens.accentText else tokens.muted,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) tokens.accentText else tokens.muted,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CrewEmptyCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaLabel: String,
    onCta: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(onClick = onCta) {
                Text(ctaLabel)
            }
        }
    }
}

@Composable
fun LocalModeBanner(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOnline by com.example.data.network.NetworkConnectivityObserver.observeIsOnline(context)
        .collectAsStateWithLifecycle(initialValue = true)

    val tokens = CrewTheme.tokens
    val badgeColor = if (isOnline) tokens.onlineDot else tokens.liveCoral
    val statusText = if (isOnline) "Synced" else "Offline · Check connection"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

