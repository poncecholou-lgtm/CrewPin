package com.example.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max

private val RippleEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private val IconBounceEasing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

@Stable
class ThemeTransitionController(
    val isTransitioning: () -> Boolean,
    val requestThemeChange: (targetIsSunny: Boolean, originInRoot: Offset?) -> Unit,
    val requestToggleTheme: (originInRoot: Offset?) -> Unit,
    val rootOffset: () -> Offset
)

val LocalThemeTransition = staticCompositionLocalOf {
    ThemeTransitionController(
        isTransitioning = { false },
        requestThemeChange = { _, _ -> },
        requestToggleTheme = { },
        rootOffset = { Offset.Zero }
    )
}

/**
 * Wraps the root app content and renders the theme-switch animation:
 * - Ripple (default): expands the new theme as a circle from the exact tap point over 520 ms,
 *   easing (0.4, 0, 0.2, 1). Old screen stays visible underneath until the circle covers it.
 * - Fade: 260 ms cross-fade.
 * - Reduce motion: 120 ms fade and no icon spin.
 * Ignores extra taps while playing, then saves the choice via [onCommitTheme].
 */
@Composable
fun ThemeTransitionHost(
    isSunny: Boolean,
    transitionMode: String,
    reduceMotion: Boolean,
    onCommitTheme: (Boolean) -> Unit,
    content: @Composable (activeIsSunny: Boolean) -> Unit
) {
    val scope = rememberCoroutineScope()
    val graphicsLayer = rememberGraphicsLayer()

    var displayIsSunny by remember { mutableStateOf(isSunny) }
    var isTransitioning by remember { mutableStateOf(false) }
    var oldSnapshot by remember { mutableStateOf<ImageBitmap?>(null) }
    var revealOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var useFadeForCurrent by remember { mutableStateOf(false) }
    var hostSize by remember { mutableStateOf(IntSize.Zero) }
    var hostPositionInRoot by remember { mutableStateOf(Offset.Zero) }
    val progress = remember { Animatable(1f) }

    // Keep displayIsSunny in sync if theme changes externally (e.g., Firestore sync on startup)
    LaunchedEffect(isSunny) {
        if (!isTransitioning && displayIsSunny != isSunny) {
            displayIsSunny = isSunny
        }
    }

    val startTransition: (Boolean, Offset?) -> Unit = { targetIsSunny, originInRoot ->
        if (!isTransitioning && targetIsSunny != displayIsSunny) {
            val mode = ThemeTransitionMode.fromStorageKey(transitionMode)
            if (mode == ThemeTransitionMode.OFF) {
                displayIsSunny = targetIsSunny
                onCommitTheme(targetIsSunny)
            } else {
            isTransitioning = true
            val resolvedFade = reduceMotion || mode == ThemeTransitionMode.FADE
            useFadeForCurrent = resolvedFade

            val localOrigin = if (originInRoot != null && originInRoot != Offset.Unspecified) {
                Offset(
                    x = (originInRoot.x - hostPositionInRoot.x).coerceIn(0f, hostSize.width.toFloat().coerceAtLeast(1f)),
                    y = (originInRoot.y - hostPositionInRoot.y).coerceIn(0f, hostSize.height.toFloat().coerceAtLeast(1f))
                )
            } else {
                Offset(hostSize.width / 2f, (70f * 2.5f).coerceAtMost(hostSize.height / 2f))
            }
            revealOrigin = localOrigin

            scope.launch {
                val captured = runCatching {
                    if (hostSize.width > 0 && hostSize.height > 0) {
                        graphicsLayer.toImageBitmap()
                    } else null
                }.getOrNull()

                if (captured != null) {
                    oldSnapshot = captured
                    progress.snapTo(0f)
                    displayIsSunny = targetIsSunny

                    val durationMs = when {
                        reduceMotion -> 120
                        resolvedFade -> 260
                        else -> 520
                    }
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = durationMs,
                            easing = if (resolvedFade) CubicBezierEasing(0.2f, 0f, 0f, 1f) else RippleEasing
                        )
                    )
                    oldSnapshot = null
                    isTransitioning = false
                    onCommitTheme(targetIsSunny)
                } else {
                    // Fallback when snapshot isn't available (e.g., initial layout)
                    displayIsSunny = targetIsSunny
                    isTransitioning = false
                    onCommitTheme(targetIsSunny)
                }
            }
            }
        }
    }

    val controller = remember(displayIsSunny, isTransitioning, transitionMode, reduceMotion, hostPositionInRoot) {
        ThemeTransitionController(
            isTransitioning = { isTransitioning },
            requestThemeChange = startTransition,
            requestToggleTheme = { origin -> startTransition(!displayIsSunny, origin) },
            rootOffset = { hostPositionInRoot }
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalThemeTransition provides controller) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    hostPositionInRoot = coords.positionInRoot()
                }
                .onSizeChanged { hostSize = it }
        ) {
            // Keep the outgoing theme snapshot visible underneath until the new theme covers it
            val snap = oldSnapshot
            if (isTransitioning && snap != null) {
                Image(
                    bitmap = snap,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Live new theme layer, revealed via expanding circle or cross-fade
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (isTransitioning && useFadeForCurrent) {
                            alpha = progress.value
                        } else {
                            alpha = 1f
                        }
                    }
                    .drawWithContent {
                        if (isTransitioning && !useFadeForCurrent && snap != null) {
                            val w = size.width
                            val h = size.height
                            val cx = if (revealOrigin != Offset.Unspecified) revealOrigin.x else w / 2f
                            val cy = if (revealOrigin != Offset.Unspecified) revealOrigin.y else h / 2f
                            val maxRadius = hypot(max(cx, w - cx).toDouble(), max(cy, h - cy).toDouble()).toFloat()
                            val currentRadius = (maxRadius * progress.value).coerceAtLeast(0.5f)
                            val revealPath = Path().apply {
                                addOval(Rect(cx - currentRadius, cy - currentRadius, cx + currentRadius, cy + currentRadius))
                            }
                            clipPath(revealPath) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            graphicsLayer.record {
                                this@drawWithContent.drawContent()
                            }
                            drawLayer(graphicsLayer)
                        }
                    }
            ) {
                CrewPinTheme(isSunny = displayIsSunny) {
                    content(displayIsSunny)
                }
            }

            // Absorb extra taps while transition is playing
            if (isTransitioning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures { /* Ignore extra taps while playing */ }
                        }
                )
            }
        }
    }
}

/**
 * Sun/Moon quick-switch button for the Chat header.
 * Swaps the icon with a spin (-120° -> 0°), scale (0.4 -> 1.0), and small bounce
 * over 400 ms after a 140 ms delay (skipped when reduceMotion is true).
 */
@Composable
fun ThemeQuickToggleButton(
    isSunny: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val controller = LocalThemeTransition.current
    val tokens = CrewTheme.tokens
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    var lastSunny by remember { mutableStateOf(isSunny) }
    var animToken by remember { mutableIntStateOf(0) }
    val rotation = remember { Animatable(0f) }
    val scale = remember { Animatable(1f) }
    val iconAlpha = remember { Animatable(1f) }

    LaunchedEffect(isSunny) {
        if (lastSunny != isSunny) {
            lastSunny = isSunny
            animToken++
        }
    }

    LaunchedEffect(animToken) {
        if (animToken > 0 && !reduceMotion) {
            rotation.snapTo(-120f)
            scale.snapTo(0.4f)
            iconAlpha.snapTo(0f)
            delay(140L)
            launch {
                rotation.animateTo(0f, tween(400, easing = IconBounceEasing))
            }
            launch {
                scale.animateTo(1f, tween(400, easing = IconBounceEasing))
            }
            launch {
                iconAlpha.animateTo(1f, tween(260))
            }
        } else {
            rotation.snapTo(0f)
            scale.snapTo(1f)
            iconAlpha.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .onGloballyPositioned { coords = it }
            .clip(CircleShape)
            .pointerInput(controller) {
                detectTapGestures { localOffset ->
                    val pos = coords?.let { c ->
                        if (c.isAttached) c.positionInRoot() + localOffset else null
                    }
                    controller.requestToggleTheme(pos)
                }
            }
            .semantics {
                role = Role.Button
                contentDescription = if (isSunny) "Switch to Midnight theme" else "Switch to Sunny theme"
            }
            .testTag("theme_quick_toggle_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tokens.softAccent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isSunny) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                contentDescription = null,
                tint = tokens.accentText,
                modifier = Modifier
                    .size(19.dp)
                    .graphicsLayer {
                        rotationZ = rotation.value
                        scaleX = scale.value
                        scaleY = scale.value
                        alpha = iconAlpha.value
                    }
            )
        }
    }
}

/**
 * Two large side-by-side cards (Sunny and Midnight), each with a miniature Chat screen preview,
 * a check badge on the selected card, and exact tap coordinate reporting for the ripple transition.
 */
@Composable
fun ThemePreviewCardPair(
    isSunnySelected: Boolean,
    onSelectTheme: (targetIsSunny: Boolean, originInRoot: Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTokens = CrewTheme.tokens
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ThemePreviewCard(
            choice = AppThemeChoice.SUNNY,
            selected = isSunnySelected,
            activeTokens = activeTokens,
            onTap = { origin -> onSelectTheme(true, origin) },
            modifier = Modifier
                .weight(1f)
                .testTag("theme_card_sunny")
        )
        ThemePreviewCard(
            choice = AppThemeChoice.MIDNIGHT,
            selected = !isSunnySelected,
            activeTokens = activeTokens,
            onTap = { origin -> onSelectTheme(false, origin) },
            modifier = Modifier
                .weight(1f)
                .testTag("theme_card_midnight")
        )
    }
}

@Composable
private fun ThemePreviewCard(
    choice: AppThemeChoice,
    selected: Boolean,
    activeTokens: CrewThemeTokens,
    onTap: (Offset?) -> Unit,
    modifier: Modifier = Modifier
) {
    val previewTokens = if (choice.isSunny) SunnyTokens else MidnightTokens
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val borderColor = if (selected) activeTokens.primary else activeTokens.border

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords = it }
                .then(
                    if (selected && activeTokens.isSunny) {
                        Modifier.shadow(8.dp, RoundedCornerShape(16.dp), ambientColor = activeTokens.primary.copy(alpha = 0.25f), spotColor = activeTokens.primary.copy(alpha = 0.25f))
                    } else Modifier
                )
                .clip(RoundedCornerShape(16.dp))
                .background(activeTokens.card)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(16.dp)
                )
                .pointerInput(onTap) {
                    detectTapGestures { localOffset ->
                        val pos = coords?.let { c ->
                            if (c.isAttached) c.positionInRoot() + localOffset else null
                        }
                        onTap(pos)
                    }
                }
                .semantics {
                    role = Role.Button
                    this.selected = selected
                    contentDescription = "${choice.label} theme, ${choice.subtitle}"
                }
                .padding(8.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Miniature Chat screen preview matching theme-switch-transition.html
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(146.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewTokens.background)
                        .border(1.dp, previewTokens.borderSubtle, RoundedCornerShape(10.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 9.dp)
                    ) {
                        // Header bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(previewTokens.text)
                        )
                        Spacer(modifier = Modifier.height(7.dp))

                        // 3 Note pills
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(
                                previewTokens.noteYellow to 24.dp,
                                previewTokens.notePink to 18.dp,
                                previewTokens.noteMint to 20.dp
                            ).forEach { (style, width) ->
                                Box(
                                    modifier = Modifier
                                        .width(width)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(style.background)
                                        .then(
                                            if (style.border != Color.Transparent) {
                                                Modifier.border(0.5.dp, style.border, RoundedCornerShape(4.dp))
                                            } else Modifier
                                        )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        // 3 Avatars
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(previewTokens.previewAvatarBlue)
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(previewTokens.previewAvatarPurple)
                            )
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(previewTokens.previewAvatarBlue)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))

                        // Incoming chat bubble
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height(18.dp)
                                .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 9.dp, bottomEnd = 9.dp, bottomStart = 9.dp))
                                .background(previewTokens.bubbleOtherBg)
                                .border(
                                    width = 0.75.dp,
                                    color = previewTokens.bubbleOtherBorder,
                                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 9.dp, bottomEnd = 9.dp, bottomStart = 9.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        // Outgoing chat bubble
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.48f)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(topStart = 9.dp, topEnd = 3.dp, bottomEnd = 9.dp, bottomStart = 9.dp))
                                    .background(previewTokens.primary)
                            )
                        }
                    }

                    // Bottom nav bar preview
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(24.dp)
                            .background(previewTokens.navBg)
                            .border(0.5.dp, previewTokens.borderSubtle),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(26.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(previewTokens.softAccent)
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(previewTokens.navInactiveIcon.copy(alpha = 0.45f))
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(previewTokens.navInactiveIcon.copy(alpha = 0.45f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = choice.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = activeTokens.text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = choice.subtitle,
                    fontSize = 11.sp,
                    color = activeTokens.muted,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Checkmark badge on selected card
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(activeTokens.primary)
                    .border(2.dp, activeTokens.background, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = activeTokens.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
