package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.CrewBadge
import com.example.ui.CrewPinUiState
import com.example.ui.computeCrewLeaderboard
import com.example.ui.computeMyCrewBadges
import com.example.ui.theme.CrewTheme

/**
 * Large copyable invite code card dialog triggered by the invite QR icon button.
 * Intentionally displays a clear readable invite code card (no fake QR bitmap).
 */
@Composable
fun InviteCodeCardDialog(
    crewName: String,
    inviteCode: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    CrewCenteredDialog(
        onDismiss = onDismiss,
        testTag = "invite_code_card_dialog"
    ) { dismiss ->
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.softAccent),
            contentAlignment = Alignment.Center
        ) {
            CrewIcon(
                name = "invite-link",
                contentDescription = null,
                tint = tokens.accentText,
                size = 26.dp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = crewName.ifBlank { "Invite to crew" },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Share this code so friends can join your crew right away.",
            fontSize = 13.sp,
            color = tokens.muted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.background,
            border = BorderStroke(1.5.dp, tokens.border),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onCopy)
                .testTag("invite_code_large_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "INVITE CODE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.2.sp,
                    color = tokens.muted
                )
                Text(
                    text = inviteCode.ifBlank { "------" },
                    fontSize = 26.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = tokens.text,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Tap card to copy",
                    fontSize = 11.sp,
                    color = tokens.accentText
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onCopy,
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("invite_dialog_copy_button")
        ) {
            CrewIcon(
                name = "copy",
                contentDescription = "Copy invite code",
                tint = tokens.onPrimary,
                size = 16.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Copy code", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = onShare,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, tokens.border),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("invite_dialog_share_button")
        ) {
            CrewIcon(
                name = "share",
                contentDescription = "Share invite",
                tint = tokens.text,
                size = 16.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Share invite", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.text)
        }
        TextButton(
            onClick = dismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
        }
    }
}

/**
 * Daily check-in leaderboard and crew badges dialog backed by live Firestore state.
 */
@Composable
fun CrewLeaderboardDialog(
    uiState: CrewPinUiState,
    onDismiss: () -> Unit
) {
    val tokens = CrewTheme.tokens
    var selectedTab by remember { mutableIntStateOf(0) }
    val leaderboard = remember(
        uiState.publicProfiles,
        uiState.friends,
        uiState.chatMessages,
        uiState.pings,
        uiState.settings.streakCount,
        uiState.settings.myName,
        uiState.activeCrew?.id
    ) {
        computeCrewLeaderboard(uiState)
    }
    val badges = remember(
        uiState.chatMessages,
        uiState.pings,
        uiState.settings.streakCount,
        uiState.settings.bingoCheckedCsv,
        uiState.settings.myName
    ) {
        computeMyCrewBadges(uiState)
    }
    val earnedCount = badges.count { it.earned }

    CrewCenteredDialog(
        onDismiss = onDismiss,
        testTag = "crew_leaderboard_dialog"
    ) { dismiss ->
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(tokens.tileYellow.background),
            contentAlignment = Alignment.Center
        ) {
            CrewIcon(
                name = "admin",
                contentDescription = null,
                tint = tokens.tileYellow.content,
                size = 24.dp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Leaderboard & badges",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.text
        )
        Text(
            text = "$earnedCount/${badges.size} badges earned · ${uiState.settings.streakCount}d streak",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
        )

        // Compact pill tab switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(tokens.background)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Leaderboard", "Badges").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (active) tokens.softAccent else tokens.background)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 8.dp)
                        .testTag("leaderboard_tab_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) tokens.accentText else tokens.muted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (selectedTab == 0) {
                if (leaderboard.isEmpty()) {
                    Text(
                        text = "Check in daily to climb the crew leaderboard.",
                        fontSize = 13.sp,
                        color = tokens.muted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    )
                } else {
                    leaderboard.forEachIndexed { index, entry ->
                        val rankTile = when (entry.rank) {
                            1 -> tokens.tileYellow
                            2 -> tokens.tilePurple
                            3 -> tokens.tileMint
                            else -> null
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (entry.isMe) tokens.softAccent.copy(alpha = 0.55f) else tokens.background)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(rankTile?.background ?: tokens.card)
                                    .border(
                                        width = if (rankTile == null) 1.dp else 0.dp,
                                        color = if (rankTile == null) tokens.border else tokens.background,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "#${entry.rank}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rankTile?.content ?: tokens.muted
                                )
                            }
                            EmojiAvatar(
                                emoji = entry.emoji,
                                colorIndex = index % 6,
                                size = 32.dp,
                                photoUri = uiState.resolveMemberPhotoUrl(entry.userId, entry.name),
                                userId = entry.userId,
                                displayName = entry.name,
                                defaultAvatarChoice = uiState.resolveMemberAvatarChoice(entry.userId, entry.name)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = entry.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (entry.isMe) {
                                        Text(
                                            text = "You",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = tokens.accentText
                                        )
                                    }
                                }
                                Text(
                                    text = "${entry.checkInCount} pins · ${entry.messageCount} msgs",
                                    fontSize = 11.sp,
                                    color = tokens.muted
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (entry.streakDays > 0) tokens.tileYellow.background else tokens.card
                            ) {
                                Text(
                                    text = "${entry.streakDays}d",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (entry.streakDays > 0) tokens.tileYellow.content else tokens.muted,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (index < leaderboard.lastIndex && !entry.isMe) {
                            HorizontalDivider(color = tokens.borderSubtle.copy(alpha = 0.5f))
                        }
                    }
                }
            } else {
                badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { badge ->
                            CrewBadgeCard(
                                badge = badge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        TextButton(
            onClick = dismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Done", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
        }
    }
}

@Composable
private fun CrewBadgeCard(
    badge: CrewBadge,
    modifier: Modifier = Modifier
) {
    val tokens = CrewTheme.tokens
    val tile = when (badge.tone) {
        "mint" -> tokens.tileMint
        "yellow" -> tokens.tileYellow
        "pink" -> tokens.tilePink
        else -> tokens.tilePurple
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (badge.earned) tile.background.copy(alpha = 0.55f) else tokens.background,
        border = BorderStroke(1.dp, if (badge.earned) tile.background else tokens.borderSubtle),
        modifier = modifier.alpha(if (badge.earned) 1f else 0.62f)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (badge.earned) tile.background else tokens.card),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = badge.iconName,
                    contentDescription = null,
                    tint = if (badge.earned) tile.content else tokens.muted,
                    size = 17.dp
                )
            }
            Text(
                text = badge.label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = badge.description,
                fontSize = 11.sp,
                color = tokens.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
