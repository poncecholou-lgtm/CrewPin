package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.isFirebaseConfigured
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.theme.CrewTheme
import kotlin.math.roundToInt
import kotlin.math.sin

private data class AuthFeature(
    val icon: String,
    val title: String,
    val caption: String
)

private val authFeatures = listOf(
    AuthFeature("nav-map", "Live map", "See who's out"),
    AuthFeature("nav-chat", "Group chat", "Talk it out"),
    AuthFeature("nav-music", "Shared music", "Play together"),
    AuthFeature("nav-vault", "Memory vault", "Keep the moments")
)

private val authHeroBadges = listOf(
    "💬" to Alignment.TopStart,
    "📍" to Alignment.TopEnd,
    "🎵" to Alignment.CenterEnd
)

@Composable
fun CrewAuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val hasFirebase = remember(context) { isFirebaseConfigured(context) }
    val tokens = CrewTheme.tokens
    val reduceMotion = rememberReduceMotion()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val heroIn by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 460),
        label = "authHeroIn"
    )
    val textIn by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 420,
            delayMillis = if (reduceMotion) 0 else 80
        ),
        label = "authTextIn"
    )
    val gridIn by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 420,
            delayMillis = if (reduceMotion) 0 else 160
        ),
        label = "authGridIn"
    )
    val actionsIn by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 420,
            delayMillis = if (reduceMotion) 0 else 240
        ),
        label = "authActionsIn"
    )

    // Skip the infinite transition entirely when the phone has animations off.
    val heroScaleState: State<Float>?
    val floatPhaseState: State<Float>?
    val dotPulseState: State<Float>?
    if (reduceMotion) {
        heroScaleState = null
        floatPhaseState = null
        dotPulseState = null
    } else {
        val motion = rememberInfiniteTransition(label = "authMotion")
        heroScaleState = motion.animateFloat(
            initialValue = 1f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "authHeroScale"
        )
        floatPhaseState = motion.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "authFloatPhase"
        )
        dotPulseState = motion.animateFloat(
            initialValue = 1f,
            targetValue = 1.45f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "authDotPulse"
        )
    }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                onAuthSuccess()
            },
            onUnauthenticated = { }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(tokens.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 10.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Brand row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = heroIn
                        translationY = (1f - heroIn) * 16.dp.toPx()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                val pulse = dotPulseState?.value ?: 1f
                                scaleX = pulse
                                scaleY = pulse
                            }
                            .clip(CircleShape)
                            .background(tokens.primary)
                    )
                    Text(
                        text = "CrewPin",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = tokens.softAccent
                ) {
                    Text(
                        text = "Welcome",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.accentText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hero image card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .graphicsLayer {
                        alpha = heroIn
                        translationY = (1f - heroIn) * 22.dp.toPx()
                    }
                    .clip(RoundedCornerShape(28.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_crewpin_hero_1797619867573),
                    contentDescription = "Friends hanging out together",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = heroScaleState?.value ?: 1f
                            scaleX = scale
                            scaleY = scale
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0f to Color.Transparent,
                                    0.45f to Color.Transparent,
                                    1f to tokens.overlayScrim.copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                authHeroBadges.forEachIndexed { index, (emoji, alignment) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.card.copy(alpha = 0.93f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(alignment)
                            .padding(10.dp)
                            .clearAndSetSemantics {}
                            .offset {
                                val phase = floatPhaseState?.value ?: 0f
                                IntOffset(0, (sin(phase + index * 2.1f) * 4f * density).roundToInt())
                            }
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 15.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp)
                ) {
                    Text(
                        text = "Good times, pinned.",
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.whiteOnMedia
                    )
                    Text(
                        text = "Your crew's hangouts, all in one place.",
                        fontSize = 12.sp,
                        color = tokens.whiteOnMedia.copy(alpha = 0.85f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Your crew, one tap away.",
                fontSize = 24.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.text,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = textIn
                    translationY = (1f - textIn) * 18.dp.toPx()
                }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "A live hangout map, group chat, shared music and notes in one cozy space.",
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = tokens.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = textIn
                    translationY = (1f - textIn) * 18.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Feature grid
            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = gridIn
                    translationY = (1f - gridIn) * 18.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                authFeatures.withIndex().chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (index, feature) ->
                            val tile = tokens.tileStyleForIndex(index)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = tokens.card,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .offset {
                                                val phase = floatPhaseState?.value ?: 0f
                                                IntOffset(0, (sin(phase + index * 1.7f) * 1.5f * density).roundToInt())
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(tile.background),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CrewIcon(
                                            name = feature.icon,
                                            contentDescription = null,
                                            tint = tile.content,
                                            size = 18.dp
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = feature.title,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = tokens.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = feature.caption,
                                            fontSize = 10.sp,
                                            color = tokens.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val error = errorMessage
            if (error != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.tilePink.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .graphicsLayer { alpha = actionsIn }
                ) {
                    Text(
                        text = error,
                        fontSize = 12.sp,
                        color = tokens.tilePink.content,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            val startGoogleSignIn: () -> Unit = {
                errorMessage = null
                isLoading = true
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = {
                        isLoading = false
                        onAuthSuccess()
                    },
                    onAuthError = { msg ->
                        isLoading = false
                        errorMessage = msg
                    },
                    onAuthCancelled = {
                        isLoading = false
                    }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = actionsIn
                        translationY = (1f - actionsIn) * 18.dp.toPx()
                    },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = startGoogleSignIn,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = tokens.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(tokens.card),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "G",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.primary
                                )
                            }
                            Text(
                                text = "Continue with Google",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onContinueAsGuest,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, tokens.border),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = tokens.card,
                        contentColor = tokens.text
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("guest_mode_button")
                ) {
                    Text(
                        text = "Explore as guest",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (hasFirebase) {
                    "Requires internet for live crew sync & music streaming."
                } else {
                    "Local preview ready — internet needed for music & cloud sync."
                },
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = tokens.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = actionsIn }
            )
        }
    }
}
