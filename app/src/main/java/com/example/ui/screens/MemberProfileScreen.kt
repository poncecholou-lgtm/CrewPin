package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AvatarChoice
import com.example.data.local.MemberProfileTarget
import com.example.data.local.UserGender
import com.example.data.local.canViewMemberGender
import com.example.data.local.formatLastSeen
import com.example.data.local.formatRelativeShort
import com.example.data.local.isPresenceActuallyOnline
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemberProfileScreen(
    target: MemberProfileTarget,
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    reduceMotion: Boolean,
    onDismiss: () -> Unit,
    onEditOwnProfile: () -> Unit,
    onMessageMember: (displayName: String) -> Unit,
    onPlanWithMember: () -> Unit,
    onViewOnMap: (userId: String) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    val isSelf = (target.userId.isNotBlank() && target.userId == uiState.currentUserId) ||
        (target.userId.isBlank() && target.fallbackName.equals(uiState.settings.myName, ignoreCase = true))

    val publicDoc = remember(target, uiState.publicProfiles) {
        if (isSelf) null else uiState.publicProfileFor(target.userId, target.fallbackName)
    }

    val resolvedUid = if (isSelf) uiState.currentUserId else publicDoc?.userId?.ifBlank { target.userId } ?: target.userId
    val displayName = when {
        isSelf -> uiState.settings.myName
        !publicDoc?.displayName.isNullOrBlank() -> publicDoc.displayName
        else -> target.fallbackName.ifBlank { "Member" }
    }
    val username = when {
        isSelf -> uiState.profile?.username?.ifBlank { uiState.settings.myUsername } ?: uiState.settings.myUsername
        else -> publicDoc?.username.orEmpty()
    }
    val bio = when {
        isSelf -> uiState.profile?.bio?.ifBlank { uiState.settings.bio } ?: uiState.settings.bio
        else -> publicDoc?.bio.orEmpty()
    }
    val avatarChoiceKey = when {
        isSelf -> uiState.profile?.avatarChoice?.ifBlank { uiState.settings.defaultAvatarChoice } ?: uiState.settings.defaultAvatarChoice
        else -> publicDoc?.avatarChoice?.ifBlank { target.fallbackAvatarChoice } ?: target.fallbackAvatarChoice
    }
    val resolvedAvatar = remember(avatarChoiceKey, resolvedUid, displayName) {
        when (avatarChoiceKey.lowercase()) {
            "blue" -> AvatarChoice.BLUE
            "purple" -> AvatarChoice.PURPLE
            "google" -> AvatarChoice.GOOGLE
            else -> if (resolveDefaultAvatar(resolvedUid, displayName) == DefaultAvatar.PURPLE) {
                AvatarChoice.PURPLE
            } else {
                AvatarChoice.BLUE
            }
        }
    }
    val resolvedPhotoUrl = when {
        isSelf && resolvedAvatar == AvatarChoice.GOOGLE -> uiState.googlePhotoUrl ?: uiState.profile?.photoUrl
        !isSelf && resolvedAvatar == AvatarChoice.GOOGLE -> publicDoc?.photoUrl ?: target.fallbackPhotoUrl
        else -> null
    }

    val sharesCrew = remember(uiState.crews, resolvedUid, isSelf) {
        isSelf || uiState.crews.any { resolvedUid in it.memberUids } ||
            uiState.friends.any { it.id == resolvedUid || it.name.equals(displayName, ignoreCase = true) }
    }
    val showGenderChip = remember(isSelf, publicDoc, uiState.profile, sharesCrew) {
        if (isSelf) {
            uiState.profile?.gender != null
        } else {
            publicDoc != null && canViewMemberGender(
                isOwner = false,
                showGender = publicDoc.showGender,
                sharesCrew = sharesCrew
            ) && !publicDoc.gender.isNullOrBlank()
        }
    }
    val genderLabel = remember(isSelf, publicDoc, uiState.profile) {
        val raw = if (isSelf) uiState.profile?.gender else publicDoc?.gender
        UserGender.fromStorageKey(raw)?.label
    }

    val isAdminInActiveCrew = remember(uiState.activeCrew, resolvedUid, isSelf) {
        val crew = uiState.activeCrew ?: return@remember false
        crew.ownerId == resolvedUid || resolvedUid in crew.adminUids || (isSelf && uiState.isCrewAdmin)
    }

    var nowPresenceMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            nowPresenceMs = System.currentTimeMillis()
        }
    }
    val isOnline = if (isSelf) {
        !uiState.isGuestMode &&
            uiState.isDeviceOnline &&
            uiState.settings.presenceStatus != com.example.data.prefs.PresenceStatus.OFFLINE
    } else {
        publicDoc != null && isPresenceActuallyOnline(
            isOnline = publicDoc.isOnline,
            lastSeenAtMs = publicDoc.lastSeenAtMs,
            nowMs = nowPresenceMs
        )
    }
    val lastSeenLabel = remember(isSelf, isOnline, publicDoc?.lastSeenAtMs, nowPresenceMs) {
        if (isSelf) {
            if (isOnline) "online now" else "offline"
        } else {
            formatLastSeen(isOnline, publicDoc?.lastSeenAtMs ?: 0L, nowPresenceMs)
        }
    }

    val joinedMs = remember(isSelf, uiState.profile?.createdAt, publicDoc?.joinedAtMs) {
        if (isSelf) uiState.profile?.createdAt?.toDate()?.time ?: 0L
        else publicDoc?.joinedAtMs ?: 0L
    }
    val joinedLabel = remember(joinedMs) {
        if (joinedMs > 0L) SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(Date(joinedMs))
        else ""
    }
    val streakCount = if (isSelf) uiState.settings.streakCount else (publicDoc?.streakCount?.toInt() ?: 0)
    val memoriesTogether = remember(uiState.memories, displayName, resolvedUid) {
        uiState.memories.count {
            it.userId == resolvedUid || it.addedBy.equals(displayName, ignoreCase = true)
        }
    }

    val isBlocked = !isSelf && resolvedUid.isNotBlank() && resolvedUid in uiState.myBlockedUids
    val isMuted = !isSelf && resolvedUid.isNotBlank() && resolvedUid in uiState.myMutedUids
    val hiddenByBlock = !isSelf && uiState.isHiddenMember(resolvedUid)

    val livePin = remember(uiState.activeComeThroughs, resolvedUid, displayName, hiddenByBlock) {
        if (hiddenByBlock) null
        else uiState.activeComeThroughs.firstOrNull {
            (resolvedUid.isNotBlank() && it.userId == resolvedUid) ||
                it.friendName.equals(displayName, ignoreCase = true)
        }
    }
    val remainingLocationMins = remember(livePin?.expiresAtMs) {
        val exp = livePin?.expiresAtMs ?: return@remember null
        ((exp - System.currentTimeMillis()) / 60_000L).toInt().takeIf { it > 0 }
    }

    val listeningTrack = if (hiddenByBlock) null else publicDoc?.listeningTrack?.takeIf {
        publicDoc.listeningActive && it.isNotBlank()
    }
    val listeningArtist = publicDoc?.listeningArtist.orEmpty()

    val recentNotes = remember(uiState.crewNotes, resolvedUid, displayName, hiddenByBlock) {
        if (hiddenByBlock) emptyList()
        else uiState.crewNotes.filter {
            (resolvedUid.isNotBlank() && it.userId == resolvedUid) ||
                it.senderName.equals(displayName, ignoreCase = true)
        }.take(2)
    }

    val crewsInCommon = remember(uiState.crews, resolvedUid, publicDoc?.crewIds, isSelf) {
        if (isSelf) uiState.crews.map { it.name }
        else {
            val fromDoc = publicDoc?.crewIds.orEmpty().toSet()
            uiState.crews.filter {
                resolvedUid in it.memberUids || it.id in fromDoc
            }.map { it.name }
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportReason by remember { mutableStateOf("") }

    // 240 ms slide + avatar grow transition honoring system reduceMotion
    val slideOffset = remember { Animatable(if (reduceMotion) 0f else 1f) }
    val avatarScale = remember { Animatable(if (reduceMotion) 1f else 0.55f) }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            slideOffset.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        }
    }
    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            avatarScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = onDismiss)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .safeDrawingPadding()
                .graphicsLayer {
                    translationX = size.width * 0.14f * slideOffset.value
                    alpha = 1f - (slideOffset.value * 0.35f)
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
            ) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("member_profile_back_button")
                    ) {
                        CrewIcon(
                            name = "back",
                            contentDescription = "Back",
                            size = 24.dp,
                            tint = colors.onSurfaceVariant
                        )
                    }
                    if (!isSelf) {
                        Box {
                            IconButton(
                                onClick = { menuExpanded = true },
                                modifier = Modifier.testTag("member_profile_more_button")
                            ) {
                                CrewIcon(
                                    name = "more",
                                    contentDescription = "More options",
                                    size = 24.dp,
                                    tint = colors.onSurfaceVariant
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isMuted) "Unmute" else "Mute") },
                                    leadingIcon = {
                                        CrewIcon("notifications", null, size = 18.dp, tint = colors.onSurfaceVariant)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.toggleMuteMember(resolvedUid, displayName)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isBlocked) "Unblock" else "Block") },
                                    leadingIcon = {
                                        CrewIcon("hide", null, size = 18.dp, tint = colors.error)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        viewModel.toggleBlockMember(resolvedUid, displayName)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Report") },
                                    leadingIcon = {
                                        CrewIcon("warning", null, size = 18.dp, tint = colors.error)
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        reportReason = ""
                                        showReportDialog = true
                                    }
                                )
                                if (uiState.isCrewAdmin && resolvedUid.isNotBlank() && resolvedUid != uiState.activeCrew?.ownerId) {
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("Remove from crew", color = colors.error) },
                                        leadingIcon = {
                                            CrewIcon("delete", "Remove from crew", size = 18.dp, tint = colors.error)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            val isRoster = uiState.friends.any { it.id == resolvedUid }
                                            viewModel.kickMember(resolvedUid, displayName, isFriendRoster = isRoster)
                                            onDismiss()
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!listeningTrack.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceContainerHigh,
                                border = BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CrewIcon("listening", null, size = 14.dp, tint = colors.primary)
                                    Text(
                                        text = "Listening now · $listeningTrack",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .graphicsLayer {
                                    scaleX = avatarScale.value
                                    scaleY = avatarScale.value
                                }
                        ) {
                            ProfileAvatarPreview(
                                avatarChoice = resolvedAvatar,
                                googlePhotoUrl = resolvedPhotoUrl,
                                size = 96.dp
                            )
                            if (isOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(colors.primary)
                                        .border(2.5.dp, colors.background, CircleShape)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onBackground
                        )
                        val metaLine = listOfNotNull(
                            username.takeIf { it.isNotBlank() }?.let { "@$it" },
                            lastSeenLabel.takeIf { it.isNotBlank() }
                        ).joinToString(" · ")
                        if (metaLine.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = metaLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceVariant
                            )
                        }

                        if (isAdminInActiveCrew || (showGenderChip && !genderLabel.isNullOrBlank())) {
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isAdminInActiveCrew) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.primary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, colors.primary)
                                    ) {
                                        Text(
                                            text = "Crew admin",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (showGenderChip && !genderLabel.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = colors.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = genderLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (bio.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = bio,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.widthIn(max = 260.dp)
                            )
                        }
                    }

                    // Action buttons
                    Spacer(modifier = Modifier.height(16.dp))
                    if (isSelf) {
                        Button(
                            onClick = {
                                onDismiss()
                                onEditOwnProfile()
                            },
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("member_profile_edit_self_button")
                        ) {
                            CrewIcon("edit", null, size = 18.dp, tint = colors.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Edit profile", fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onMessageMember(displayName)
                                },
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = colors.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("member_profile_message_button")
                            ) {
                                CrewIcon("nav-chat", null, size = 18.dp, tint = colors.onPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Message", fontWeight = FontWeight.SemiBold)
                            }
                            Surface(
                                onClick = {
                                    onDismiss()
                                    onPlanWithMember()
                                },
                                shape = RoundedCornerShape(24.dp),
                                color = colors.surfaceContainerHigh,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("member_profile_plan_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CrewIcon("plan", null, size = 18.dp, tint = colors.onSurface)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Plan",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurface
                                    )
                                }
                            }
                            Surface(
                                onClick = {
                                    val shareLine = if (username.isNotBlank()) "$displayName (@$username) on CrewPin"
                                    else "$displayName on CrewPin"
                                    CrewShareHelper.shareText(context, "$displayName on CrewPin", shareLine)
                                },
                                shape = CircleShape,
                                color = colors.surfaceContainerHigh,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("member_profile_share_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CrewIcon("share", "Share profile", size = 18.dp, tint = colors.onSurface)
                                }
                            }
                        }
                    }

                    // 3-stat strip (hide items without data)
                    if (joinedLabel.isNotBlank() || streakCount > 0 || memoriesTogether > 0) {
                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = colors.outlineVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            if (joinedLabel.isNotBlank()) {
                                MemberStatItem(value = joinedLabel, label = "Joined", modifier = Modifier.weight(1f))
                            }
                            if (streakCount > 0) {
                                MemberStatItem(
                                    value = "$streakCount ${if (streakCount == 1) "day" else "days"}",
                                    label = "Check-in streak",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (memoriesTogether > 0) {
                                MemberStatItem(
                                    value = "$memoriesTogether",
                                    label = "Memories together",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }

                    // Now playing card (only if actively sharing from Spotify)
                    if (!listeningTrack.isNullOrBlank()) {
                        MemberSectionHeading("NOW PLAYING")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(colors.surfaceContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CrewIcon("song", null, size = 20.dp, tint = colors.onSurfaceVariant)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = listeningTrack,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = listOfNotNull(
                                            listeningArtist.takeIf { it.isNotBlank() },
                                            "from Spotify"
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                CrewIcon("play", "Now playing", size = 20.dp, tint = colors.primary)
                            }
                        }
                    }

                    // On the map card (only while sharing live location)
                    if (livePin != null) {
                        MemberSectionHeading("ON THE MAP")
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CrewIcon("live", null, size = 20.dp, tint = colors.primary)
                                Text(
                                    text = if (remainingLocationMins != null) {
                                        "Shared your spot for $remainingLocationMins min"
                                    } else {
                                        "Shared your spot until off"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "View",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onDismiss()
                                            onViewOnMap(resolvedUid)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("member_profile_view_map_button")
                                )
                            }
                        }
                    }

                    // Recent notes (last 2)
                    if (recentNotes.isNotEmpty()) {
                        MemberSectionHeading("RECENT NOTES")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            recentNotes.forEach { note ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = colors.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.onSurface
                                        )
                                        val rel = formatRelativeShort(note.createdAtMs)
                                        if (rel.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = rel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Crews in common
                    if (crewsInCommon.isNotEmpty()) {
                        MemberSectionHeading("CREWS IN COMMON")
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(bottom = 24.dp)
                        ) {
                            crewsInCommon.forEach { crewName ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = colors.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = crewName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report $displayName") },
            text = {
                OutlinedTextField(
                    value = reportReason,
                    onValueChange = { reportReason = it.take(300) },
                    label = { Text("Reason") },
                    placeholder = { Text("Tell us what happened") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.reportMember(resolvedUid, displayName, reportReason)
                        showReportDialog = false
                    },
                    enabled = reportReason.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text("Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MemberStatItem(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MemberSectionHeading(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp)
    )
}
