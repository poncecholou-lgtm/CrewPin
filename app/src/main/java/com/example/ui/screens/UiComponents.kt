package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountStatus
import com.example.data.local.ApiProvider
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CrimsonExhausted
import com.example.ui.theme.EmeraldHealthy
import com.example.ui.theme.SlateStandby
import com.example.ui.theme.TerracottaPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val OPENROUTER_FREE_MODELS = listOf(
    "openrouter/free" to "Auto Free",
    "google/gemma-4-31b-it:free" to "Gemma 4 31B Free",
    "nvidia/nemotron-3.5-lightning:free" to "Nemotron Lightning Free",
    "google/gemma-4-26b-a4b-it:free" to "Gemma 4 26B Free"
)

val GEMINI_FREE_MODELS = listOf(
    "gemini-3.8-flash" to "Gemini 3.8 Flash",
    "gemini-3.6-flash" to "Gemini 3.6 Flash",
    "gemini-3.5-flash-lite" to "Gemini 3.5 Flash Lite"
)

val CLAUDE_MODELS = listOf(
    "claude-sonnet-4-20250514" to "Claude Sonnet 4",
    "claude-3-7-sonnet-latest" to "Claude 3.7 Sonnet",
    "claude-3-5-haiku-latest" to "Claude 3.5 Haiku",
    "claude-opus-4-20250514" to "Claude Opus 4"
)

fun modelsForProvider(provider: ApiProvider): List<Pair<String, String>> = when (provider) {
    ApiProvider.OPENROUTER -> OPENROUTER_FREE_MODELS
    ApiProvider.GEMINI -> GEMINI_FREE_MODELS
    ApiProvider.ANTHROPIC -> CLAUDE_MODELS
}

fun modelDisplayName(modelId: String): String {
    return (OPENROUTER_FREE_MODELS + GEMINI_FREE_MODELS + CLAUDE_MODELS)
        .firstOrNull { it.first == modelId }?.second ?: modelId
}

fun formatTokens(tokens: Long): String {
    return when {
        tokens >= 1_000_000L -> String.format(Locale.US, "%.2fM", tokens / 1_000_000f)
        tokens >= 1_000L -> String.format(Locale.US, "%.1fk", tokens / 1_000f)
        else -> tokens.toString()
    }
}

fun formatTimeShort(epochMs: Long): String {
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(epochMs))
}

fun formatCooldownRemaining(untilMs: Long?): String {
    if (untilMs == null) return "Cooldown active"
    val diffMs = (untilMs - System.currentTimeMillis()).coerceAtLeast(0L)
    val mins = (diffMs / 60_000L).toInt()
    return if (mins <= 1) "Resets < 1m" else "Resets in ${mins}m"
}

fun AccountStatus.displayLabel(): String = when (this) {
    AccountStatus.ACTIVE -> "IN USE"
    AccountStatus.STANDBY -> "READY"
    AccountStatus.LOW_QUOTA -> "LOW"
    AccountStatus.EXHAUSTED -> "EMPTY"
    AccountStatus.PAUSED -> "PAUSED"
    AccountStatus.INVALID_KEY -> "FIX KEY"
}

fun AccountStatus.accentColor(): Color = when (this) {
    AccountStatus.ACTIVE -> EmeraldHealthy
    AccountStatus.STANDBY -> TerracottaPrimary
    AccountStatus.LOW_QUOTA -> AmberSecondary
    AccountStatus.EXHAUSTED -> CrimsonExhausted
    AccountStatus.PAUSED -> SlateStandby
    AccountStatus.INVALID_KEY -> CrimsonExhausted
}

@Composable
fun StatusPill(
    status: AccountStatus,
    modifier: Modifier = Modifier
) {
    val color = status.accentColor()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = status.displayLabel(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun ProviderBadge(
    provider: ApiProvider,
    modifier: Modifier = Modifier
) {
    val accent = when (provider) {
        ApiProvider.OPENROUTER -> EmeraldHealthy
        ApiProvider.GEMINI -> AmberSecondary
        ApiProvider.ANTHROPIC -> TerracottaPrimary
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (provider.isFreeTierFriendly) "${provider.badge} FREE" else provider.badge,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent
        )
    }
}

@Composable
fun TokenGaugeRing(
    progress: Float,
    accentColor: Color,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 112.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 260f),
        label = "token_gauge"
    )
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokeWidth = 10.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = accentColor,
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
