package com.example.ui.screens

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.prefs.CrewPetKind
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SunsetCoral
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun AnimatedCrewPet(
    pet: CrewPetKind,
    isVibing: Boolean = false,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
    onPetTapped: () -> Unit = {}
) {
    var tapBurstCount by remember { mutableIntStateOf(0) }
    var showHearts by remember { mutableStateOf(false) }

    LaunchedEffect(tapBurstCount) {
        if (tapBurstCount > 0) {
            showHearts = true
            delay(1100L)
            showHearts = false
        }
    }

    val tapScale by animateFloatAsState(
        targetValue = if (showHearts) 1.14f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "petTapScale"
    )

    val infinite = rememberInfiniteTransition(label = "petMotion")
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.283185f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isVibing) 900 else 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bobPhase"
    )
    val tailSwing by infinite.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isVibing) 320 else 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tailSwing"
    )
    val blinkTick by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blinkTick"
    )
    val earWiggle by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isVibing) 450 else 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "earWiggle"
    )

    val bobAmplitude = if (isVibing) 4.5f else 2.5f

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "${pet.displayName} the ${pet.speciesLabel}, tap to pet" }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button
            ) {
                tapBurstCount++
                onPetTapped()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .scale(tapScale)
                .graphicsLayer {
                    translationY = (sin(bobPhase.toDouble()).toFloat() * bobAmplitude).dp.toPx()
                }
        ) {
            val isBlinking = blinkTick in 0.90f..0.95f
            when (pet) {
                CrewPetKind.CAT -> drawCuteCat(tailSwing, earWiggle, isBlinking, isVibing || showHearts)
                CrewPetKind.DOG -> drawCuteDog(tailSwing, earWiggle, isBlinking, isVibing || showHearts)
                CrewPetKind.BUNNY -> drawCuteBunny(tailSwing, earWiggle, isBlinking, isVibing || showHearts)
                CrewPetKind.BEAR -> drawCuteBear(tailSwing, earWiggle, isBlinking, isVibing || showHearts)
            }
        }

        AnimatedVisibility(
            visible = showHearts,
            enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SoftRose,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "💖",
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = isVibing && !showHearts,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .graphicsLayer {
                    translationY = (sin(bobPhase.toDouble()).toFloat() * bobAmplitude * 0.8f).dp.toPx()
                }
        ) {
            Text("♪", color = GoldenAmber, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

private fun DrawScope.drawCuteCat(
    tailSwing: Float,
    earWiggle: Float,
    isBlinking: Boolean,
    happy: Boolean
) {
    val w = size.width
    val h = size.height
    val fur = Color(0xFFFFDFC4)
    val stripe = Color(0xFFF3A775)
    val earPink = Color(0xFFFF9DB5)
    val ink = Color(0xFF2B2233)

    // Swishing tail
    rotate(degrees = tailSwing, pivot = Offset(w * 0.74f, h * 0.74f)) {
        val tail = Path().apply {
            moveTo(w * 0.72f, h * 0.76f)
            cubicTo(w * 0.94f, h * 0.72f, w * 0.95f, h * 0.45f, w * 0.83f, h * 0.42f)
        }
        drawPath(
            path = tail,
            color = stripe,
            style = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        )
    }

    // Chubby body
    drawRoundRect(
        color = fur,
        topLeft = Offset(w * 0.25f, h * 0.56f),
        size = Size(w * 0.50f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
    )
    // Little paws
    drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.37f, h * 0.87f))
    drawCircle(color = Color.White, radius = w * 0.08f, center = Offset(w * 0.63f, h * 0.87f))

    // Left & Right pointy ears
    rotate(degrees = earWiggle * 0.5f, pivot = Offset(w * 0.30f, h * 0.30f)) {
        val leftEar = Path().apply {
            moveTo(w * 0.20f, h * 0.38f)
            lineTo(w * 0.24f, h * 0.12f)
            lineTo(w * 0.42f, h * 0.27f)
            close()
        }
        drawPath(leftEar, fur)
        val leftInner = Path().apply {
            moveTo(w * 0.24f, h * 0.34f)
            lineTo(w * 0.26f, h * 0.18f)
            lineTo(w * 0.37f, h * 0.28f)
            close()
        }
        drawPath(leftInner, earPink)
    }

    rotate(degrees = -earWiggle * 0.5f, pivot = Offset(w * 0.70f, h * 0.30f)) {
        val rightEar = Path().apply {
            moveTo(w * 0.80f, h * 0.38f)
            lineTo(w * 0.76f, h * 0.12f)
            lineTo(w * 0.58f, h * 0.27f)
            close()
        }
        drawPath(rightEar, fur)
        val rightInner = Path().apply {
            moveTo(w * 0.76f, h * 0.34f)
            lineTo(w * 0.74f, h * 0.18f)
            lineTo(w * 0.63f, h * 0.28f)
            close()
        }
        drawPath(rightInner, earPink)
    }

    // Head
    drawOval(
        color = fur,
        topLeft = Offset(w * 0.18f, h * 0.22f),
        size = Size(w * 0.64f, h * 0.50f)
    )
    // Forehead tabby stripes
    drawLine(stripe, Offset(w * 0.50f, h * 0.24f), Offset(w * 0.50f, h * 0.31f), strokeWidth = w * 0.035f, cap = StrokeCap.Round)
    drawLine(stripe, Offset(w * 0.42f, h * 0.25f), Offset(w * 0.44f, h * 0.31f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
    drawLine(stripe, Offset(w * 0.58f, h * 0.25f), Offset(w * 0.56f, h * 0.31f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)

    // Rosy cheeks
    drawCircle(earPink.copy(alpha = 0.55f), radius = w * 0.065f, center = Offset(w * 0.28f, h * 0.52f))
    drawCircle(earPink.copy(alpha = 0.55f), radius = w * 0.065f, center = Offset(w * 0.72f, h * 0.52f))

    // Eyes
    drawPetEyes(w, h, ink, isBlinking, happy)

    // Nose & 'w' smile
    drawCircle(earPink, radius = w * 0.032f, center = Offset(w * 0.50f, h * 0.51f))
    val mouth = Path().apply {
        moveTo(w * 0.43f, h * 0.55f)
        quadraticTo(w * 0.465f, h * 0.59f, w * 0.50f, h * 0.55f)
        quadraticTo(w * 0.535f, h * 0.59f, w * 0.57f, h * 0.55f)
    }
    drawPath(mouth, ink, style = Stroke(width = w * 0.028f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Whiskers
    drawLine(ink.copy(alpha = 0.55f), Offset(w * 0.14f, h * 0.47f), Offset(w * 0.25f, h * 0.49f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
    drawLine(ink.copy(alpha = 0.55f), Offset(w * 0.14f, h * 0.53f), Offset(w * 0.25f, h * 0.53f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
    drawLine(ink.copy(alpha = 0.55f), Offset(w * 0.86f, h * 0.47f), Offset(w * 0.75f, h * 0.49f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
    drawLine(ink.copy(alpha = 0.55f), Offset(w * 0.86f, h * 0.53f), Offset(w * 0.75f, h * 0.53f), strokeWidth = w * 0.022f, cap = StrokeCap.Round)
}

private fun DrawScope.drawCuteDog(
    tailSwing: Float,
    earWiggle: Float,
    isBlinking: Boolean,
    happy: Boolean
) {
    val w = size.width
    val h = size.height
    val coat = Color(0xFFFFCA7A)
    val earBrown = Color(0xFFB5693A)
    val cream = Color(0xFFFFF2DF)
    val cheek = Color(0xFFFF8AA8)
    val ink = Color(0xFF2B2233)

    // Happy wagging tail
    rotate(degrees = tailSwing * 1.2f, pivot = Offset(w * 0.73f, h * 0.76f)) {
        drawLine(
            color = coat,
            start = Offset(w * 0.72f, h * 0.76f),
            end = Offset(w * 0.91f, h * 0.55f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Round
        )
    }

    // Body + red collar
    drawRoundRect(
        color = coat,
        topLeft = Offset(w * 0.26f, h * 0.56f),
        size = Size(w * 0.48f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
    )
    drawRoundRect(
        color = SunsetCoral,
        topLeft = Offset(w * 0.33f, h * 0.62f),
        size = Size(w * 0.34f, h * 0.07f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )
    drawCircle(GoldenAmber, radius = w * 0.04f, center = Offset(w * 0.50f, h * 0.69f))

    // Floppy ears
    rotate(degrees = earWiggle, pivot = Offset(w * 0.22f, h * 0.34f)) {
        drawOval(earBrown, Offset(w * 0.10f, h * 0.28f), Size(w * 0.18f, h * 0.34f))
    }
    rotate(degrees = -earWiggle, pivot = Offset(w * 0.78f, h * 0.34f)) {
        drawOval(earBrown, Offset(w * 0.72f, h * 0.28f), Size(w * 0.18f, h * 0.34f))
    }

    // Head + muzzle
    drawOval(coat, Offset(w * 0.20f, h * 0.20f), Size(w * 0.60f, h * 0.48f))
    drawOval(cream, Offset(w * 0.34f, h * 0.44f), Size(w * 0.32f, h * 0.20f))

    // Cheeks + eyes
    drawCircle(cheek.copy(alpha = 0.5f), radius = w * 0.06f, center = Offset(w * 0.28f, h * 0.50f))
    drawCircle(cheek.copy(alpha = 0.5f), radius = w * 0.06f, center = Offset(w * 0.72f, h * 0.50f))
    drawPetEyes(w, h, ink, isBlinking, happy)

    // Shiny nose + tongue
    drawOval(ink, Offset(w * 0.45f, h * 0.46f), Size(w * 0.10f, h * 0.068f))
    if (happy) {
        drawRoundRect(
            color = SoftRose,
            topLeft = Offset(w * 0.465f, h * 0.54f),
            size = Size(w * 0.07f, h * 0.08f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
    } else {
        val smile = Path().apply {
            moveTo(w * 0.44f, h * 0.55f)
            quadraticTo(w * 0.50f, h * 0.59f, w * 0.56f, h * 0.55f)
        }
        drawPath(smile, ink, style = Stroke(width = w * 0.028f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCuteBunny(
    tailSwing: Float,
    earWiggle: Float,
    isBlinking: Boolean,
    happy: Boolean
) {
    val w = size.width
    val h = size.height
    val fur = Color(0xFFF6F2FF)
    val pink = Color(0xFFFF98BA)
    val ink = Color(0xFF2B2233)

    // Fluffy cotton tail
    drawCircle(
        color = Color.White,
        radius = w * 0.09f,
        center = Offset(w * 0.78f + (tailSwing * 0.12f), h * 0.77f)
    )

    // Tall bunny ears
    rotate(degrees = -10f + earWiggle, pivot = Offset(w * 0.36f, h * 0.34f)) {
        drawOval(fur, Offset(w * 0.28f, h * 0.06f), Size(w * 0.16f, h * 0.34f))
        drawOval(pink.copy(alpha = 0.75f), Offset(w * 0.32f, h * 0.11f), Size(w * 0.08f, h * 0.23f))
    }
    rotate(degrees = 10f - earWiggle, pivot = Offset(w * 0.64f, h * 0.34f)) {
        drawOval(fur, Offset(w * 0.56f, h * 0.06f), Size(w * 0.16f, h * 0.34f))
        drawOval(pink.copy(alpha = 0.75f), Offset(w * 0.60f, h * 0.11f), Size(w * 0.08f, h * 0.23f))
    }

    // Body & head
    drawRoundRect(
        color = fur,
        topLeft = Offset(w * 0.28f, h * 0.58f),
        size = Size(w * 0.44f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
    )
    drawOval(fur, Offset(w * 0.21f, h * 0.26f), Size(w * 0.58f, h * 0.44f))

    // Cheeks + eyes + pink nose
    drawCircle(pink.copy(alpha = 0.55f), radius = w * 0.065f, center = Offset(w * 0.30f, h * 0.53f))
    drawCircle(pink.copy(alpha = 0.55f), radius = w * 0.065f, center = Offset(w * 0.70f, h * 0.53f))
    drawPetEyes(w, h, ink, isBlinking, happy, eyeOffsetY = h * 0.02f)
    drawCircle(pink, radius = w * 0.032f, center = Offset(w * 0.50f, h * 0.53f))
    val smile = Path().apply {
        moveTo(w * 0.44f, h * 0.57f)
        quadraticTo(w * 0.50f, h * 0.61f, w * 0.56f, h * 0.57f)
    }
    drawPath(smile, ink, style = Stroke(width = w * 0.026f, cap = StrokeCap.Round))
}

private fun DrawScope.drawCuteBear(
    tailSwing: Float,
    earWiggle: Float,
    isBlinking: Boolean,
    happy: Boolean
) {
    val w = size.width
    val h = size.height
    val fur = Color(0xFFB77B57)
    val cream = Color(0xFFFFEBD6)
    val pink = Color(0xFFFF8AA8)
    val ink = Color(0xFF2B2233)

    // Round ears
    drawCircle(fur, radius = w * 0.12f, center = Offset(w * 0.27f, h * 0.26f + (earWiggle * 0.2f)))
    drawCircle(cream, radius = w * 0.06f, center = Offset(w * 0.27f, h * 0.26f + (earWiggle * 0.2f)))
    drawCircle(fur, radius = w * 0.12f, center = Offset(w * 0.73f, h * 0.26f - (earWiggle * 0.2f)))
    drawCircle(cream, radius = w * 0.06f, center = Offset(w * 0.73f, h * 0.26f - (earWiggle * 0.2f)))

    // Body + belly
    drawRoundRect(
        color = fur,
        topLeft = Offset(w * 0.26f, h * 0.56f),
        size = Size(w * 0.48f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f)
    )
    drawOval(cream, Offset(w * 0.36f, h * 0.66f), Size(w * 0.28f, h * 0.20f))

    // Head + muzzle
    drawOval(fur, Offset(w * 0.20f, h * 0.22f), Size(w * 0.60f, h * 0.48f))
    drawOval(cream, Offset(w * 0.36f, h * 0.44f), Size(w * 0.28f, h * 0.18f))

    // Cheeks + eyes + nose
    drawCircle(pink.copy(alpha = 0.55f), radius = w * 0.06f, center = Offset(w * 0.29f, h * 0.51f))
    drawCircle(pink.copy(alpha = 0.55f), radius = w * 0.06f, center = Offset(w * 0.71f, h * 0.51f))
    drawPetEyes(w, h, ink, isBlinking, happy)
    drawOval(ink, Offset(w * 0.455f, h * 0.47f), Size(w * 0.09f, h * 0.06f))
    val smile = Path().apply {
        moveTo(w * 0.44f, h * 0.55f)
        quadraticTo(w * 0.50f, h * 0.59f, w * 0.56f, h * 0.55f)
    }
    drawPath(smile, ink, style = Stroke(width = w * 0.026f, cap = StrokeCap.Round))
}

private fun DrawScope.drawPetEyes(
    w: Float,
    h: Float,
    ink: Color,
    isBlinking: Boolean,
    happy: Boolean,
    eyeOffsetY: Float = 0f
) {
    val leftX = w * 0.37f
    val rightX = w * 0.63f
    val eyeY = h * 0.43f + eyeOffsetY

    if (isBlinking) {
        drawLine(ink, Offset(leftX - w * 0.04f, eyeY), Offset(leftX + w * 0.04f, eyeY), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
        drawLine(ink, Offset(rightX - w * 0.04f, eyeY), Offset(rightX + w * 0.04f, eyeY), strokeWidth = w * 0.028f, cap = StrokeCap.Round)
    } else if (happy) {
        val leftArc = Path().apply {
            moveTo(leftX - w * 0.045f, eyeY + h * 0.015f)
            quadraticTo(leftX, eyeY - h * 0.04f, leftX + w * 0.045f, eyeY + h * 0.015f)
        }
        val rightArc = Path().apply {
            moveTo(rightX - w * 0.045f, eyeY + h * 0.015f)
            quadraticTo(rightX, eyeY - h * 0.04f, rightX + w * 0.045f, eyeY + h * 0.015f)
        }
        drawPath(leftArc, ink, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
        drawPath(rightArc, ink, style = Stroke(width = w * 0.03f, cap = StrokeCap.Round))
    } else {
        drawCircle(ink, radius = w * 0.046f, center = Offset(leftX, eyeY))
        drawCircle(ink, radius = w * 0.046f, center = Offset(rightX, eyeY))
        // Sparkle eye shine
        drawCircle(Color.White, radius = w * 0.017f, center = Offset(leftX - w * 0.014f, eyeY - h * 0.014f))
        drawCircle(Color.White, radius = w * 0.017f, center = Offset(rightX - w * 0.014f, eyeY - h * 0.014f))
    }
}

@Composable
fun CrewPetCompanionBar(
    petKind: CrewPetKind,
    isVibing: Boolean,
    customMessage: String? = null,
    onPetSelect: (CrewPetKind) -> Unit,
    modifier: Modifier = Modifier
) {
    var petNote by remember(petKind) { mutableStateOf(customMessage ?: petKind.vibeLine) }
    val happyNotes = remember {
        listOf(
            "Yay! Extra head pats unlocked! 💖",
            "Ready to hang with the crew! ✨",
            "Drop a pin or queue a Soundtrip song! 🎶",
            "Purrfect vibes only! 🐾"
        )
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(SunsetCoral.copy(alpha = 0.5f), LavenderPop.copy(alpha = 0.5f)))
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.radialGradient(
                                listOf(LavenderPop.copy(alpha = 0.28f), ElectricSky.copy(alpha = 0.12f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedCrewPet(
                        pet = petKind,
                        isVibing = isVibing,
                        size = 68.dp,
                        onPetTapped = { petNote = happyNotes.random() }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${petKind.displayName} the ${petKind.speciesLabel}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TagPill(if (isVibing) "VIBING" else "TAP PET", if (isVibing) GoldenAmber else SoftRose)
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = customMessage ?: petNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CrewPetKind.entries.forEach { kind ->
                    val selected = kind == petKind
                    FilterChip(
                        selected = selected,
                        onClick = { onPetSelect(kind) },
                        label = { Text("${kind.emoji} ${kind.speciesLabel}", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetCoral.copy(alpha = 0.22f),
                            selectedLabelColor = SunsetCoral
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun BeginnerQuickGuideCard(
    title: String,
    steps: List<Pair<String, String>>,
    accent: Color = MintPulse,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.10f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.40f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Hide quick tip", modifier = Modifier.size(18.dp))
                }
            }
            steps.forEach { (badge, desc) ->
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(badge, fontSize = 14.sp)
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
