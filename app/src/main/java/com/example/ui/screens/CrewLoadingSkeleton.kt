package com.example.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrewTheme

@Composable
private fun CrewSkeletonBox(modifier: Modifier, shape: Shape, brush: Brush) {
    Box(modifier = modifier.clip(shape).background(brush))
}

/**
 * Cream loading screen with skeleton rows for the chat shell.
 * Shown while the signed-in state is still loading instead of a blank spinner.
 */
@Composable
fun CrewLoadingSkeleton(modifier: Modifier = Modifier) {
    val tokens = CrewTheme.tokens
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val isLowEnd = remember(context) {
        com.example.CrewPinApplication.detectLowEndDevice(context)
    }
    val base = tokens.border
    val highlight = tokens.cardAlt
    val brush: Brush = if (reduceMotion || isLowEnd) {
        SolidColor(base)
    } else {
        val shimmerWidth = with(LocalDensity.current) { 420.dp.toPx() }
        val transition = rememberInfiniteTransition(label = "crew_loading_shimmer")
        val shimmerPos by transition.animateFloat(
            initialValue = -1f,
            targetValue = 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "crew_loading_shimmer_pos"
        )
        Brush.linearGradient(
            colors = listOf(base, highlight, base),
            start = Offset(shimmerPos * shimmerWidth, 0f),
            end = Offset((shimmerPos + 0.7f) * shimmerWidth, shimmerWidth * 0.25f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
            .systemBarsPadding()
            .testTag("crew_loading_skeleton")
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CrewSkeletonBox(
                modifier = Modifier
                    .width(148.dp)
                    .height(20.dp),
                shape = RoundedCornerShape(10.dp),
                brush = brush
            )
            CrewSkeletonBox(modifier = Modifier.size(34.dp), shape = CircleShape, brush = brush)
        }

        // Crew notes row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) {
                Column(
                    modifier = Modifier.width(64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CrewSkeletonBox(
                        modifier = Modifier
                            .width(54.dp)
                            .height(22.dp),
                        shape = RoundedCornerShape(11.dp),
                        brush = brush
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CrewSkeletonBox(modifier = Modifier.size(46.dp), shape = CircleShape, brush = brush)
                }
            }
        }

        // Message rows
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            listOf(0.70f, 0.45f, 0.80f, 0.55f).forEach { bubbleFraction ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CrewSkeletonBox(modifier = Modifier.size(36.dp), shape = CircleShape, brush = brush)
                    Column(modifier = Modifier.weight(1f)) {
                        CrewSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(0.4f)
                                .height(12.dp),
                            shape = RoundedCornerShape(6.dp),
                            brush = brush
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CrewSkeletonBox(
                            modifier = Modifier
                                .fillMaxWidth(bubbleFraction)
                                .height(34.dp),
                            shape = RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 16.dp,
                                bottomEnd = 16.dp,
                                bottomStart = 16.dp
                            ),
                            brush = brush
                        )
                    }
                }
            }
        }

        // Bottom navigation preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(tokens.navBg)
        ) {
            HorizontalDivider(thickness = 1.dp, color = tokens.border)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp)
            ) {
                listOf(
                    "nav-chat" to "Chat",
                    "nav-map" to "Map",
                    "nav-music" to "Music",
                    "nav-vault" to "Vault",
                    "nav-crew" to "Crew"
                ).forEachIndexed { index, (iconName, label) ->
                    val selected = index == 0
                    val tint = if (selected) tokens.accentText else tokens.navInactiveIcon
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .height(30.dp)
                                .width(if (selected) 56.dp else 56.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(if (selected) tokens.softAccent else tokens.navBg),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(
                                name = iconName,
                                contentDescription = null,
                                tint = tint,
                                size = 20.dp
                            )
                        }
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = tint
                        )
                    }
                }
            }
        }
    }
}
