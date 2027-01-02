package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CrewTheme

/**
 * Play hub screen opened from the Crew tab's "Play" card.
 * Keeps Crew tab clean without adding a sixth bottom navigation tab.
 */
@Composable
fun CrewPlayScreen(
    bingoCheckedCount: Int,
    badgesEarnedCount: Int,
    streakDays: Int,
    onBack: () -> Unit,
    onOpenBingo: () -> Unit,
    onOpenPickWheel: () -> Unit,
    onOpenArcade: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val tokens = CrewTheme.tokens

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("crew_play_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("play_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Crew",
                        tint = tokens.text
                    )
                }
                Column {
                    Text(
                        text = "Play",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text
                    )
                    Text(
                        text = "Games & friendly competition for your crew",
                        fontSize = 12.sp,
                        color = tokens.muted
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(tokens.cardRadius),
                color = tokens.card,
                border = BorderStroke(1.dp, tokens.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PlayMenuRow(
                        icon = Icons.Outlined.GridView,
                        tileBg = tokens.tilePurple.background,
                        tileTint = tokens.tilePurple.content,
                        title = "Hangout bingo",
                        subtitle = "$bingoCheckedCount/9 checked",
                        testTag = "play_open_bingo_row",
                        onClick = onOpenBingo
                    )
                    HorizontalDivider(color = tokens.borderSubtle)
                    PlayMenuRow(
                        icon = Icons.Outlined.Casino,
                        tileBg = tokens.tilePink.background,
                        tileTint = tokens.tilePink.content,
                        title = "Pick for us",
                        subtitle = "Spin the wheel for the crew",
                        testTag = "play_open_pick_wheel_row",
                        onClick = onOpenPickWheel
                    )
                    HorizontalDivider(color = tokens.borderSubtle)
                    PlayMenuRow(
                        icon = Icons.Outlined.SportsEsports,
                        tileBg = tokens.tileMint.background,
                        tileTint = tokens.tileMint.content,
                        title = "Crew arcade",
                        subtitle = "Reflex clash, Most likely & Match",
                        testTag = "play_open_crew_arcade_row",
                        onClick = onOpenArcade
                    )
                    HorizontalDivider(color = tokens.borderSubtle)
                    PlayMenuRow(
                        icon = Icons.Outlined.EmojiEvents,
                        tileBg = tokens.tileYellow.background,
                        tileTint = tokens.tileYellow.content,
                        title = "Leaderboard & badges",
                        subtitle = "$badgesEarnedCount/6 badges earned · ${streakDays}d streak",
                        testTag = "play_open_leaderboard_row",
                        onClick = onOpenLeaderboard
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PlayMenuRow(
    icon: ImageVector,
    tileBg: Color,
    tileTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = CrewTheme.tokens
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tileTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = tokens.text
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = tokens.muted
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = tokens.muted,
            modifier = Modifier.size(20.dp)
        )
    }
}
