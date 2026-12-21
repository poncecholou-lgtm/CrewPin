package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrewTheme
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private data class PickOption(val emoji: String, val label: String)

private data class PickPack(val title: String, val options: List<PickOption>)

private val pickPacks = listOf(
    PickPack(
        title = "What to eat?",
        options = listOf(
            PickOption("🌮", "Tacos"),
            PickOption("🍕", "Pizza"),
            PickOption("🍜", "Ramen"),
            PickOption("🍔", "Burgers"),
            PickOption("🍣", "Sushi"),
            PickOption("🥗", "Café"),
            PickOption("🍿", "Movie snacks"),
            PickOption("🍦", "Dessert")
        )
    ),
    PickPack(
        title = "What to do?",
        options = listOf(
            PickOption("☕", "Coffee run"),
            PickOption("🌇", "Rooftop hangout"),
            PickOption("🎳", "Bowling"),
            PickOption("🎬", "Movie night"),
            PickOption("🎮", "Game night"),
            PickOption("🚶", "Long walk"),
            PickOption("🎤", "Karaoke"),
            PickOption("🏖️", "Day trip")
        )
    )
)

private fun selectedSectorIndex(rotationDegrees: Float, sectorCount: Int): Int {
    val sweep = 360f / sectorCount
    val normalized = ((360f - (rotationDegrees % 360f)) % 360f)
    return floor(normalized / sweep).toInt().coerceIn(0, sectorCount - 1)
}

/** Animated "Pick for us" decision wheel for when the crew cannot agree. */
@Composable
fun CrewPickForUsDialog(
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val reduceMotion = rememberReduceMotion()

    var packIndex by remember { mutableIntStateOf(0) }
    var isSpinning by remember { mutableStateOf(false) }
    var resultIndex by remember { mutableStateOf<Int?>(null) }
    val rotation = remember { Animatable(0f) }
    val emojiPaint = remember {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textAlign = android.graphics.Paint.Align.CENTER
        }
    }
    val pack = pickPacks[packIndex]
    val sliceColors = remember(tokens) {
        listOf(
            tokens.primary,
            tokens.tileYellow.background,
            tokens.liveCoral,
            tokens.tileMint.background,
            tokens.tilePurple.background,
            tokens.tilePink.background,
            tokens.onlineDot,
            tokens.tileYellow.background
        )
    }

    CrewCenteredDialog(
        onDismiss = onDismiss,
        testTag = "pick_for_us_dialog"
    ) { dismiss ->
        Text(
            text = "Pick for us",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.text
        )
        Text(
            text = "Can't decide? Let the wheel choose.",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            pickPacks.forEachIndexed { index, item ->
                val selected = index == packIndex
                Surface(
                    onClick = {
                        if (!isSpinning && !selected) {
                            packIndex = index
                            resultIndex = null
                            scope.launch { rotation.snapTo(0f) }
                        }
                    },
                    enabled = !isSpinning,
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) tokens.softAccent else tokens.card,
                    border = BorderStroke(1.dp, if (selected) tokens.primary else tokens.border),
                    modifier = Modifier.testTag("pick_pack_$index")
                ) {
                    Text(
                        text = item.title,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) tokens.accentText else tokens.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier.size(212.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .size(212.dp)
                    .semantics {
                        contentDescription = "Decision wheel with ${pack.options.size} choices"
                    }
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 4.dp.toPx()
                val wheelTopLeft = Offset(center.x - radius, center.y - radius)
                val wheelSize = Size(radius * 2f, radius * 2f)
                val count = pack.options.size
                val sweep = 360f / count
                drawCircle(
                    color = tokens.border,
                    radius = radius + 3.dp.toPx(),
                    center = center
                )
                emojiPaint.textSize = 22.sp.toPx()
                pack.options.forEachIndexed { index, option ->
                    val start = -90f + index * sweep + rotation.value + 1.2f
                    drawArc(
                        color = sliceColors[index % sliceColors.size],
                        startAngle = start,
                        sweepAngle = sweep - 2.4f,
                        useCenter = true,
                        topLeft = wheelTopLeft,
                        size = wheelSize
                    )
                    drawArc(
                        color = tokens.card,
                        startAngle = -90f + index * sweep + rotation.value,
                        sweepAngle = sweep,
                        useCenter = true,
                        topLeft = wheelTopLeft,
                        size = wheelSize,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    val labelAngle = Math.toRadians((start + (sweep - 2.4f) / 2f).toDouble())
                    val labelX = center.x + (cos(labelAngle) * radius * 0.64f).toFloat()
                    val labelY = center.y + (sin(labelAngle) * radius * 0.64f).toFloat()
                    val offset = (emojiPaint.ascent() + emojiPaint.descent()) / 2f
                    drawContext.canvas.nativeCanvas.drawText(
                        option.emoji,
                        labelX,
                        labelY - offset,
                        emojiPaint
                    )
                }
                drawCircle(color = tokens.card, radius = 18.dp.toPx(), center = center)
                drawCircle(color = tokens.primary, radius = 6.dp.toPx(), center = center)
            }

            Surface(
                shape = CircleShape,
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.border),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CrewIcon(
                        name = "chevron-down",
                        contentDescription = null,
                        tint = tokens.primary,
                        size = 16.dp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = when {
                isSpinning -> "Spinning..."
                resultIndex != null -> {
                    val picked = pack.options[resultIndex ?: 0]
                    "Let's go: ${picked.emoji} ${picked.label}"
                }
                else -> "Pick a pack, then spin."
            },
            fontSize = 14.sp,
            fontWeight = if (resultIndex != null) FontWeight.Bold else FontWeight.Medium,
            color = if (resultIndex != null) tokens.accentText else tokens.muted,
            modifier = Modifier
                .testTag("pick_wheel_result")
                .padding(bottom = 12.dp)
        )

        Button(
            onClick = {
                if (isSpinning) return@Button
                resultIndex = null
                isSpinning = true
                scope.launch {
                    val count = pack.options.size
                    val sweep = 360f / count
                    val turns = Random.nextInt(4, 7) * 360f
                    val landing = Random.nextInt(0, (count * 100)) / 100f * sweep
                    val target = rotation.value + turns + landing
                    if (reduceMotion) {
                        rotation.snapTo(target)
                    } else {
                        rotation.animateTo(
                            targetValue = target,
                            animationSpec = tween(
                                durationMillis = 2600,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    resultIndex = selectedSectorIndex(rotation.value, count)
                    isSpinning = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            enabled = !isSpinning,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 11.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_wheel_spin_button")
        ) {
            Text("Spin the wheel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(
            onClick = dismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
        }
    }
}
