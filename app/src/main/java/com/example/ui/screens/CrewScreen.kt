package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FriendEntity
import com.example.data.local.MemberProfileTarget as ProfileViewTarget
import com.example.data.local.isPresenceActuallyOnline
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrewScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onOpenVault: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showMusicConnectDialog by remember { mutableStateOf(false) }
    var showAddFriendDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showCreateCrewDialog by remember { mutableStateOf(false) }
    var showJoinCrewDialog by remember { mutableStateOf(false) }
    var showAddCrewChooser by remember { mutableStateOf(false) }
    var showCrewMenu by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }
    var showBingoDialog by remember { mutableStateOf(false) }
    var showPickDialog by remember { mutableStateOf(false) }
    var showArcadeSheet by remember { mutableStateOf(false) }
    var showBillDialog by remember { mutableStateOf(false) }
    var showRecapDialog by remember { mutableStateOf(false) }
    var showInviteCodeCard by remember { mutableStateOf(false) }
    var showLeaderboardDialog by remember { mutableStateOf(false) }
    var heldMemberTarget by remember { mutableStateOf<MemberProfileTarget?>(null) }

    val tokens = CrewTheme.tokens
    val activeCrew = uiState.activeCrew
    val prompt = remember { todayPrompt() }
    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val checkedToday = uiState.settings.lastCheckInDay == todayKey
    val checkedTiles = remember(uiState.settings.bingoCheckedCsv) {
        parseCheckedBingo(uiState.settings.bingoCheckedCsv)
    }
    var nowPresenceMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            nowPresenceMs = System.currentTimeMillis()
        }
    }
    val onlineCount = remember(
        uiState.publicProfiles,
        uiState.settings.presenceStatus,
        uiState.isDeviceOnline,
        uiState.isGuestMode,
        uiState.crews,
        uiState.activeCrew,
        uiState.friends,
        nowPresenceMs
    ) {
        uiState.onlineMemberCount(nowPresenceMs)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .testTag("crew_lazy_column"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Active crew header + overflow menu (settings/admin/leave live in avatar menu too)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (tokens.isSunny) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(tokens.softAccent),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(
                                name = "nav-crew",
                                contentDescription = null,
                                tint = tokens.accentText,
                                size = 22.dp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeCrew?.name ?: "No Crew Selected",
                            style = if (tokens.isSunny) {
                                MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            } else {
                                MaterialTheme.typography.headlineSmall
                            },
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val totalMembers = uiState.memberNames.size
                        Text(
                            text = if (uiState.isGuestMode || !uiState.isDeviceOnline) {
                                "$totalMembers members · offline"
                            } else {
                                "$totalMembers members · $onlineCount online"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = tokens.muted
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showCrewMenu = true },
                            modifier = Modifier.testTag("crew_more_menu_button")
                        ) {
                            if (tokens.isSunny) {
                                CrewIcon(
                                    name = "more",
                                    contentDescription = "Crew options",
                                    tint = tokens.muted,
                                    size = 20.dp
                                )
                            } else {
                                Icon(Icons.Default.MoreHoriz, contentDescription = "Crew options")
                            }
                        }
                        DropdownMenu(
                            expanded = showCrewMenu,
                            onDismissRequest = { showCrewMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add friend") },
                                leadingIcon = { Icon(Icons.Default.GroupAdd, contentDescription = null) },
                                onClick = {
                                    showCrewMenu = false
                                    showAddFriendDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit crew & profile") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showCrewMenu = false
                                    showProfileDialog = true
                                }
                            )
                            if (activeCrew != null) {
                                DropdownMenuItem(
                                    text = { Text(if (uiState.isActiveCrewMuted) "Unmute notifications" else "Mute notifications") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (uiState.isActiveCrewMuted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showCrewMenu = false
                                        viewModel.toggleActiveCrewMuted()
                                    }
                                )
                            }
                            if (activeCrew != null && uiState.isCrewAdmin) {
                                DropdownMenuItem(
                                    text = { Text("Admin controls") },
                                    leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null) },
                                    onClick = {
                                        showCrewMenu = false
                                        showAdminDialog = true
                                    }
                                )
                            }
                            if (activeCrew != null && !uiState.isCrewOwner) {
                                DropdownMenuItem(
                                    text = { Text("Leave crew", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Logout,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showCrewMenu = false
                                        viewModel.leaveActiveCrew()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Single horizontal row of crew switcher chips + "+" button
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.crews.forEach { crew ->
                        val selected = crew.id == activeCrew?.id
                        Surface(
                            onClick = { viewModel.selectCrew(crew.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) {
                                if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.primaryContainer
                            } else {
                                if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = if (tokens.isSunny && selected) null else BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else if (tokens.isSunny) tokens.border
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(
                                text = crew.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (tokens.isSunny) 13.sp else 14.sp
                                ),
                                color = if (selected) {
                                    if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    if (tokens.isSunny) tokens.muted else MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = { showAddCrewChooser = true },
                        shape = RoundedCornerShape(18.dp),
                        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("crew_add_chip_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (tokens.isSunny) {
                                CrewIcon(
                                    name = "add",
                                    contentDescription = "Create or join crew",
                                    tint = tokens.muted,
                                    size = 16.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Create or join crew",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Invite code box or Create/Join empty card
            item {
                val cardShape = RoundedCornerShape(tokens.cardRadius)
                if (activeCrew != null) {
                    Surface(
                        shape = cardShape,
                        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .crewCardShadow(cardShape, tokens)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = if (tokens.isSunny) 4.dp else 6.dp, bottom = if (tokens.isSunny) 4.dp else 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (tokens.isSunny) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Invite code",
                                        fontSize = 12.sp,
                                        color = tokens.muted
                                    )
                                    Text(
                                        text = activeCrew.inviteCode,
                                        fontSize = 14.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "INVITE CODE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = activeCrew.inviteCode,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(activeCrew.inviteCode))
                                },
                                modifier = Modifier.testTag("crew_copy_invite_button")
                            ) {
                                if (tokens.isSunny) {
                                    CrewIcon(
                                        name = "copy",
                                        contentDescription = "Copy invite code",
                                        tint = tokens.muted,
                                        size = 18.dp
                                    )
                                } else {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = {
                                    CrewShareHelper.shareText(
                                        context,
                                        "Join ${activeCrew.name} on CrewPin",
                                        CrewShareHelper.formatCrewInviteShareText(activeCrew.name, activeCrew.inviteCode)
                                    )
                                },
                                modifier = Modifier.testTag("crew_share_invite_button")
                            ) {
                                if (tokens.isSunny) {
                                    CrewIcon(
                                        name = "share",
                                        contentDescription = "Share invite link",
                                        tint = tokens.muted,
                                        size = 18.dp
                                    )
                                } else {
                                    Icon(Icons.Default.Share, contentDescription = "Share invite link", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(
                                onClick = { showInviteCodeCard = true },
                                modifier = Modifier.testTag("crew_qr_invite_button")
                            ) {
                                CrewIcon(
                                    name = "qr",
                                    contentDescription = "Show large invite code card",
                                    tint = if (tokens.isSunny) tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18.dp
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = cardShape,
                        color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .crewCardShadow(cardShape, tokens)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No crew yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.text
                            )
                            Text(
                                text = "Create a crew or paste a friend's invite link to start syncing together.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.muted,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showCreateCrewDialog = true },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.primary,
                                        contentColor = tokens.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("crew_empty_create_button")
                                ) {
                                    Text("Create Crew", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { showJoinCrewDialog = true },
                                    shape = RoundedCornerShape(22.dp),
                                    border = BorderStroke(1.dp, tokens.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("crew_empty_join_button")
                                ) {
                                    Text("Join by Code", maxLines = 1, color = tokens.text, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // Compact member avatar strip (synced account members + roster friends)
            item {
                val friendNamesLower = remember(uiState.friends) {
                    uiState.friends.map { it.name.trim().lowercase(Locale.US) }.toSet()
                }
                val extraSyncedMembers = remember(uiState.syncedCrewMembers, friendNamesLower) {
                    uiState.syncedCrewMembers.filter { pub ->
                        pub.displayName.isNotBlank() &&
                            pub.displayName.trim().lowercase(Locale.US) !in friendNamesLower
                    }
                }
                if (tokens.isSunny) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Self compact avatar with online dot
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        viewModel.openMemberProfile(
                                            ProfileViewTarget(
                                                userId = uiState.currentUserId,
                                                fallbackName = uiState.settings.myName,
                                                fallbackEmoji = uiState.settings.myEmoji,
                                                fallbackAvatarChoice = uiState.resolveMemberAvatarChoice(uiState.currentUserId, uiState.settings.myName),
                                                fallbackPhotoUrl = uiState.resolveMemberPhotoUrl(uiState.currentUserId, uiState.settings.myName),
                                                originScreen = "crew"
                                            )
                                        )
                                    }
                            ) {
                                Box {
                                    EmojiAvatar(
                                        emoji = uiState.settings.myEmoji,
                                        colorIndex = 0,
                                        size = 32.dp,
                                        photoUri = uiState.resolveMemberPhotoUrl(uiState.currentUserId, uiState.settings.myName),
                                        userId = uiState.currentUserId,
                                        displayName = uiState.settings.myName,
                                        defaultAvatarChoice = uiState.resolveMemberAvatarChoice(uiState.currentUserId, uiState.settings.myName)
                                    )
                                    val selfOnline = !uiState.isGuestMode &&
                                        uiState.isDeviceOnline &&
                                        uiState.settings.presenceStatus != com.example.data.prefs.PresenceStatus.OFFLINE
                                    if (selfOnline) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(tokens.onlineDot)
                                                .border(1.5.dp, tokens.background, CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    text = "You",
                                    fontSize = 10.sp,
                                    color = tokens.muted,
                                    maxLines = 1
                                )
                            }
                            extraSyncedMembers.forEach { member ->
                                val isOnline = isPresenceActuallyOnline(
                                    isOnline = member.isOnline,
                                    lastSeenAtMs = member.lastSeenAtMs,
                                    nowMs = nowPresenceMs
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .combinedClickable(
                                            onClick = {
                                                viewModel.openMemberProfile(
                                                    ProfileViewTarget(
                                                        userId = member.userId,
                                                        fallbackName = member.displayName,
                                                        fallbackEmoji = "😄",
                                                        fallbackAvatarChoice = member.avatarChoice,
                                                        fallbackPhotoUrl = if (member.avatarChoice.equals("google", ignoreCase = true)) member.photoUrl else null,
                                                        originScreen = "crew"
                                                    )
                                                )
                                            },
                                            onLongClick = if (uiState.isCrewAdmin) {
                                                {
                                                    heldMemberTarget = MemberProfileTarget(
                                                        targetId = member.userId,
                                                        displayName = member.displayName,
                                                        emoji = "😄",
                                                        isFriendRoster = false,
                                                        isOwner = activeCrew?.ownerId == member.userId,
                                                        isAdmin = activeCrew?.adminUids?.contains(member.userId) == true
                                                    )
                                                }
                                            } else null
                                        )
                                        .testTag("crew_member_avatar_${member.displayName}")
                                ) {
                                    Box {
                                        EmojiAvatar(
                                            emoji = "😄",
                                            colorIndex = (member.displayName.hashCode() and 0x7fffffff) % 6,
                                            size = 32.dp,
                                            photoUri = if (member.avatarChoice.equals("google", ignoreCase = true)) member.photoUrl else null,
                                            userId = member.userId,
                                            displayName = member.displayName,
                                            defaultAvatarChoice = member.avatarChoice
                                        )
                                        if (isOnline) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(tokens.onlineDot)
                                                    .border(1.5.dp, tokens.background, CircleShape)
                                            )
                                        }
                                    }
                                    Text(
                                        text = member.displayName.take(8),
                                        fontSize = 10.sp,
                                        color = tokens.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                            uiState.friends.forEach { friend ->
                                val isFriendAdmin = activeCrew?.adminUids?.contains("LOCAL_ADMIN:${friend.id}") == true
                                val friendPub = uiState.publicProfileFor("", friend.name)
                                val friendUid = friendPub?.userId.orEmpty()
                                val friendAvatarChoice = uiState.resolveMemberAvatarChoice(friendUid, friend.name)
                                val friendPhotoUrl = uiState.resolveMemberPhotoUrl(friendUid, friend.name)
                                val isOnline = friendPub != null && isPresenceActuallyOnline(
                                    isOnline = friendPub.isOnline,
                                    lastSeenAtMs = friendPub.lastSeenAtMs,
                                    nowMs = nowPresenceMs
                                )
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .combinedClickable(
                                            onClick = {
                                                viewModel.openMemberProfile(
                                                    ProfileViewTarget(
                                                        userId = friendUid,
                                                        fallbackName = friend.name,
                                                        fallbackEmoji = friend.emoji,
                                                        fallbackAvatarChoice = friendAvatarChoice,
                                                        fallbackPhotoUrl = friendPhotoUrl,
                                                        originScreen = "crew"
                                                    )
                                                )
                                            },
                                            onLongClick = if (uiState.isCrewAdmin) {
                                                {
                                                    heldMemberTarget = MemberProfileTarget(
                                                        targetId = friend.id,
                                                        displayName = friend.name,
                                                        emoji = friend.emoji,
                                                        isFriendRoster = true,
                                                        isOwner = false,
                                                        isAdmin = isFriendAdmin
                                                    )
                                                }
                                            } else null
                                        )
                                        .testTag("crew_member_avatar_${friend.name}")
                                ) {
                                    Box {
                                        EmojiAvatar(
                                            emoji = friend.emoji,
                                            colorIndex = friend.colorIndex,
                                            size = 32.dp,
                                            photoUri = friendPhotoUrl,
                                            userId = friendUid,
                                            displayName = friend.name,
                                            defaultAvatarChoice = friendAvatarChoice
                                        )
                                        if (isOnline) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(tokens.onlineDot)
                                                    .border(1.5.dp, tokens.background, CircleShape)
                                            )
                                        }
                                    }
                                    Text(
                                        text = friend.name.take(8),
                                        fontSize = 10.sp,
                                        color = tokens.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = if (uiState.isGuestMode || !uiState.isDeviceOnline) "offline" else "$onlineCount online",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = tokens.muted,
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }
                        TextButton(
                            onClick = { showAddFriendDialog = true },
                            modifier = Modifier.testTag("add_friend_button")
                        ) {
                            Text(
                                text = "Add",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.accentText
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.card,
                        border = BorderStroke(1.dp, tokens.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Members",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.text
                                    )
                                    val selfOrAnyOnline = !uiState.isGuestMode && uiState.isDeviceOnline && onlineCount > 0
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (selfOrAnyOnline) tokens.softAccent else tokens.cardAlt,
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (selfOrAnyOnline) tokens.onlineDot.copy(alpha = 0.35f) else tokens.borderSubtle
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(if (selfOrAnyOnline) tokens.onlineDot else tokens.muted)
                                            )
                                            Text(
                                                text = if (uiState.isGuestMode || !uiState.isDeviceOnline) "offline" else "$onlineCount online",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (selfOrAnyOnline) tokens.accentText else tokens.muted
                                            )
                                        }
                                    }
                                }
                                TextButton(
                                    onClick = { showAddFriendDialog = true },
                                    modifier = Modifier.testTag("add_friend_button")
                                ) {
                                    Text("Add", color = tokens.accentText, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Self avatar with real-time online ring/dot
                                val selfOnline = !uiState.isGuestMode &&
                                    uiState.isDeviceOnline &&
                                    uiState.settings.presenceStatus != com.example.data.prefs.PresenceStatus.OFFLINE
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            viewModel.openMemberProfile(
                                                ProfileViewTarget(
                                                    userId = uiState.currentUserId,
                                                    fallbackName = uiState.settings.myName,
                                                    fallbackEmoji = uiState.settings.myEmoji,
                                                    fallbackAvatarChoice = uiState.resolveMemberAvatarChoice(uiState.currentUserId, uiState.settings.myName),
                                                    fallbackPhotoUrl = uiState.resolveMemberPhotoUrl(uiState.currentUserId, uiState.settings.myName),
                                                    originScreen = "crew"
                                                )
                                            )
                                        }
                                ) {
                                    Box {
                                        EmojiAvatar(
                                            emoji = uiState.settings.myEmoji,
                                            colorIndex = 0,
                                            size = 44.dp,
                                            photoUri = uiState.resolveMemberPhotoUrl(uiState.currentUserId, uiState.settings.myName),
                                            userId = uiState.currentUserId,
                                            displayName = uiState.settings.myName,
                                            defaultAvatarChoice = uiState.resolveMemberAvatarChoice(uiState.currentUserId, uiState.settings.myName)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .align(Alignment.BottomEnd)
                                                .clip(CircleShape)
                                                .background(if (selfOnline) tokens.onlineDot else tokens.muted)
                                                .border(2.dp, tokens.card, CircleShape)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "You",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.text,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                                extraSyncedMembers.forEach { member ->
                                    val isOnline = isPresenceActuallyOnline(
                                        isOnline = member.isOnline,
                                        lastSeenAtMs = member.lastSeenAtMs,
                                        nowMs = nowPresenceMs
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .combinedClickable(
                                                onClick = {
                                                    viewModel.openMemberProfile(
                                                        ProfileViewTarget(
                                                            userId = member.userId,
                                                            fallbackName = member.displayName,
                                                            fallbackEmoji = "😄",
                                                            fallbackAvatarChoice = member.avatarChoice,
                                                            fallbackPhotoUrl = if (member.avatarChoice.equals("google", ignoreCase = true)) member.photoUrl else null,
                                                            originScreen = "crew"
                                                        )
                                                    )
                                                },
                                                onLongClick = if (uiState.isCrewAdmin) {
                                                    {
                                                        heldMemberTarget = MemberProfileTarget(
                                                            targetId = member.userId,
                                                            displayName = member.displayName,
                                                            emoji = "😄",
                                                            isFriendRoster = false,
                                                            isOwner = activeCrew?.ownerId == member.userId,
                                                            isAdmin = activeCrew?.adminUids?.contains(member.userId) == true
                                                        )
                                                    }
                                                } else null
                                            )
                                            .testTag("crew_member_avatar_${member.displayName}")
                                    ) {
                                        Box {
                                            EmojiAvatar(
                                                emoji = "😄",
                                                colorIndex = (member.displayName.hashCode() and 0x7fffffff) % 6,
                                                size = 44.dp,
                                                photoUri = if (member.avatarChoice.equals("google", ignoreCase = true)) member.photoUrl else null,
                                                userId = member.userId,
                                                displayName = member.displayName,
                                                defaultAvatarChoice = member.avatarChoice
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(if (isOnline) tokens.onlineDot else tokens.muted)
                                                    .border(2.dp, tokens.card, CircleShape)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = member.displayName.take(8),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOnline) tokens.text else tokens.muted,
                                            maxLines = 1
                                        )
                                    }
                                }
                                uiState.friends.forEach { friend ->
                                    val isFriendAdmin = activeCrew?.adminUids?.contains("LOCAL_ADMIN:${friend.id}") == true
                                    val friendPub = uiState.publicProfileFor("", friend.name)
                                    val friendUid = friendPub?.userId.orEmpty()
                                    val friendAvatarChoice = uiState.resolveMemberAvatarChoice(friendUid, friend.name)
                                    val friendPhotoUrl = uiState.resolveMemberPhotoUrl(friendUid, friend.name)
                                    val isOnline = friendPub != null && isPresenceActuallyOnline(
                                        isOnline = friendPub.isOnline,
                                        lastSeenAtMs = friendPub.lastSeenAtMs,
                                        nowMs = nowPresenceMs
                                    )
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .combinedClickable(
                                                onClick = {
                                                    viewModel.openMemberProfile(
                                                        ProfileViewTarget(
                                                            userId = friendUid,
                                                            fallbackName = friend.name,
                                                            fallbackEmoji = friend.emoji,
                                                            fallbackAvatarChoice = friendAvatarChoice,
                                                            fallbackPhotoUrl = friendPhotoUrl,
                                                            originScreen = "crew"
                                                        )
                                                    )
                                                },
                                                onLongClick = if (uiState.isCrewAdmin) {
                                                    {
                                                        heldMemberTarget = MemberProfileTarget(
                                                            targetId = friend.id,
                                                            displayName = friend.name,
                                                            emoji = friend.emoji,
                                                            isFriendRoster = true,
                                                            isOwner = false,
                                                            isAdmin = isFriendAdmin
                                                        )
                                                    }
                                                } else null
                                            )
                                            .testTag("crew_member_avatar_${friend.name}")
                                    ) {
                                        Box {
                                            EmojiAvatar(
                                                emoji = friend.emoji,
                                                colorIndex = friend.colorIndex,
                                                size = 44.dp,
                                                photoUri = friendPhotoUrl,
                                                userId = friendUid,
                                                displayName = friend.name,
                                                defaultAvatarChoice = friendAvatarChoice
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(if (isOnline) tokens.onlineDot else tokens.muted)
                                                    .border(2.dp, tokens.card, CircleShape)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = friend.name.take(8),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOnline) tokens.text else tokens.muted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Today's ritual prompt card (single primary CTA on this screen)
            item {
                val promptTokens = CrewTheme.tokens
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crew_rituals_card"),
                    colors = CardDefaults.cardColors(containerColor = promptTokens.promptCardBg),
                    border = if (promptTokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(promptTokens.cardRadius)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Today's prompt · ${uiState.settings.streakCount} day streak",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (promptTokens.isSunny) 12.sp else 11.sp
                                ),
                                color = promptTokens.promptCardLabel
                            )
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = if (promptTokens.isSunny) 14.sp else 14.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = promptTokens.promptCardTitle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { viewModel.checkInDailyStreak(prompt) },
                            enabled = !checkedToday,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = promptTokens.primary,
                                contentColor = promptTokens.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("streak_check_in_button")
                        ) {
                            Text(
                                text = if (checkedToday) "Done" else "Check in",
                                fontSize = if (promptTokens.isSunny) 13.sp else 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Daily prompt photo gallery powered by crew memory photos
            item {
                val galleryTokens = CrewTheme.tokens
                val photoMemories = remember(uiState.memories) {
                    uiState.memories
                        .filter { !it.photoUri.isNullOrBlank() || !it.thumbUri.isNullOrBlank() }
                        .take(10)
                }
                if (photoMemories.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_photo_gallery"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Crew photo gallery",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = galleryTokens.text
                            )
                            TextButton(
                                onClick = onOpenVault,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    text = "See Vault",
                                    fontSize = 12.sp,
                                    color = galleryTokens.primary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            photoMemories.forEach { memory ->
                                val modelUri = memory.photoUri?.takeIf { it.isNotBlank() } ?: memory.thumbUri
                                Surface(
                                    onClick = onOpenVault,
                                    shape = RoundedCornerShape(galleryTokens.tileRadius),
                                    color = galleryTokens.card,
                                    modifier = Modifier
                                        .width(116.dp)
                                        .crewCardShadow(RoundedCornerShape(galleryTokens.tileRadius), galleryTokens)
                                        .testTag("prompt_gallery_item_${memory.id}")
                                ) {
                                    Column {
                                        com.example.ui.components.CrewAsyncImage(
                                            model = modelUri,
                                            thumbnailModel = memory.thumbUri,
                                            useThumbnailForDisplay = true,
                                            contentDescription = memory.title,
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            aspectRatio = 1f,
                                            shape = RoundedCornerShape(
                                                topStart = galleryTokens.tileRadius,
                                                topEnd = galleryTokens.tileRadius
                                            ),
                                            showRetryText = false,
                                            compactFallback = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = memory.title,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = galleryTokens.text,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Feature rows: Hangout bingo, Pick for us, Split a bill, Crew recap, Leaderboard & badges
            item {
                val rowTokens = CrewTheme.tokens
                val leaderboardEarned = remember(
                    uiState.chatMessages,
                    uiState.pings,
                    uiState.settings.streakCount,
                    uiState.settings.bingoCheckedCsv,
                    uiState.settings.myName
                ) {
                    com.example.ui.computeMyCrewBadges(uiState).count { it.earned }
                }
                if (rowTokens.isSunny) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.GridView,
                            crewIconName = "bingo",
                            title = "Hangout bingo",
                            subtitle = "${checkedTiles.size}/9 checked",
                            tileIndex = 0,
                            testTag = "open_bingo_row",
                            onClick = { showBingoDialog = true }
                        )
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.Casino,
                            crewIconName = "shuffle",
                            title = "Pick for us",
                            subtitle = "Spin the wheel for the crew",
                            tileIndex = 2,
                            testTag = "open_pick_wheel_row",
                            onClick = { showPickDialog = true }
                        )
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.SportsEsports,
                            crewIconName = null,
                            title = "Crew arcade",
                            subtitle = "Reflex clash, Most likely & Match",
                            tileIndex = 3,
                            testTag = "open_crew_arcade_row",
                            onClick = { showArcadeSheet = true }
                        )
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.ReceiptLong,
                            crewIconName = "bills",
                            title = "Split a bill",
                            subtitle = if (uiState.settlements.isEmpty()) "No unsettled bills"
                            else "${uiState.settlements.size} to settle",
                            tileIndex = 1,
                            testTag = "add_expense_button",
                            onClick = { showBillDialog = true }
                        )
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.AutoAwesome,
                            crewIconName = "recap",
                            title = "Crew recap",
                            subtitle = "View stats & share summary",
                            tileIndex = 3,
                            testTag = "open_weekly_recap_button",
                            onClick = { showRecapDialog = true }
                        )
                        HorizontalDivider(color = rowTokens.borderSubtle)
                        CrewFeatureRow(
                            icon = Icons.Default.AdminPanelSettings,
                            crewIconName = "admin",
                            title = "Leaderboard & badges",
                            subtitle = "$leaderboardEarned/6 badges earned · ${uiState.settings.streakCount}d streak",
                            tileIndex = 2,
                            testTag = "open_leaderboard_row",
                            onClick = { showLeaderboardDialog = true }
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(rowTokens.cardRadius),
                        color = rowTokens.card,
                        border = BorderStroke(1.dp, rowTokens.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            CrewFeatureRow(
                                icon = Icons.Default.GridView,
                                crewIconName = "bingo",
                                title = "Hangout bingo",
                                subtitle = "${checkedTiles.size}/9 checked",
                                tileIndex = 0,
                                testTag = "open_bingo_row",
                                onClick = { showBingoDialog = true }
                            )
                            HorizontalDivider(color = rowTokens.borderSubtle)
                            CrewFeatureRow(
                                icon = Icons.Default.Casino,
                                crewIconName = "shuffle",
                                title = "Pick for us",
                                subtitle = "Spin the wheel for the crew",
                                tileIndex = 2,
                                testTag = "open_pick_wheel_row",
                                onClick = { showPickDialog = true }
                            )
                            HorizontalDivider(color = rowTokens.borderSubtle)
                            CrewFeatureRow(
                                icon = Icons.Default.SportsEsports,
                                crewIconName = null,
                                title = "Crew arcade",
                                subtitle = "Reflex clash, Most likely & Match",
                                tileIndex = 3,
                                testTag = "open_crew_arcade_row",
                                onClick = { showArcadeSheet = true }
                            )
                            HorizontalDivider(color = rowTokens.borderSubtle)
                            CrewFeatureRow(
                                icon = Icons.Default.ReceiptLong,
                                crewIconName = "bills",
                                title = "Split a bill",
                                subtitle = if (uiState.settlements.isEmpty()) "No unsettled bills"
                                else "${uiState.settlements.size} to settle",
                                tileIndex = 1,
                                testTag = "add_expense_button",
                                onClick = { showBillDialog = true }
                            )
                            HorizontalDivider(color = rowTokens.borderSubtle)
                            CrewFeatureRow(
                                icon = Icons.Default.AutoAwesome,
                                crewIconName = "recap",
                                title = "Crew recap",
                                subtitle = "View stats & share summary",
                                tileIndex = 3,
                                testTag = "open_weekly_recap_button",
                                onClick = { showRecapDialog = true }
                            )
                            HorizontalDivider(color = rowTokens.borderSubtle)
                            CrewFeatureRow(
                                icon = Icons.Default.AdminPanelSettings,
                                crewIconName = "admin",
                                title = "Leaderboard & badges",
                                subtitle = "$leaderboardEarned/6 badges earned · ${uiState.settings.streakCount}d streak",
                                tileIndex = 2,
                                testTag = "open_leaderboard_row",
                                onClick = { showLeaderboardDialog = true }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddCrewChooser) {
        AlertDialog(
            onDismissRequest = { showAddCrewChooser = false },
            title = { Text("Add a crew") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showAddCrewChooser = false
                            showCreateCrewDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_crew_button")
                    ) {
                        Text("Create a new crew")
                    }
                    OutlinedButton(
                        onClick = {
                            showAddCrewChooser = false
                            showJoinCrewDialog = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_crew_button")
                    ) {
                        Text("Join with invite code")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddCrewChooser = false }) { Text("Close") }
            }
        )
    }

    if (showBingoDialog) {
        AlertDialog(
            onDismissRequest = { showBingoDialog = false },
            title = { Text("Hangout bingo") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CrewRitualsCard(uiState = uiState, viewModel = viewModel)
                }
            },
            confirmButton = {
                TextButton(onClick = { showBingoDialog = false }) { Text("Done") }
            }
        )
    }

    if (showPickDialog) {
        CrewPickForUsDialog(onDismiss = { showPickDialog = false })
    }

    if (showArcadeSheet) {
        CrewArcadeSheet(
            memberNames = uiState.memberNames,
            myName = uiState.settings.myName,
            currentUserId = uiState.currentUserId,
            arcadeScores = uiState.arcadeScores,
            mostLikelyRound = uiState.arcadeMostLikelyRound,
            mostLikelyVotes = uiState.arcadeMostLikelyVotes,
            onRecordReflexScore = { ms -> viewModel.recordArcadeReflexScore(ms) },
            onResetMyReflexScore = { viewModel.resetMyArcadeReflexScore() },
            onRecordMatchScore = { moves, seconds -> viewModel.recordArcadeMatchScore(moves, seconds) },
            onCastMostLikelyVote = { roundId, target -> viewModel.castArcadeMostLikelyVote(roundId, target) },
            onUpdateMostLikelyRound = { roundId, promptIdx, seed, revealed ->
                viewModel.updateArcadeMostLikelyRound(roundId, promptIdx, seed, revealed)
            },
            onDismiss = { showArcadeSheet = false }
        )
    }

    if (showBillDialog) {
        val tokens = CrewTheme.tokens
        CrewCenteredDialog(
            onDismiss = { showBillDialog = false },
            testTag = "split_bill_dialog"
        ) { dismiss ->
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tokens.tileMint.background),
                contentAlignment = Alignment.Center
            ) {
                CrewIcon(
                    name = "bills",
                    contentDescription = null,
                    tint = tokens.tileMint.content,
                    size = 24.dp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Split a bill",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.text
            )
            var billsTab by remember { mutableStateOf("active") }
            val activeBills = remember(uiState.expenses) {
                uiState.expenses.filterNot { it.linkedPlace.equals("SETTLEMENT", ignoreCase = true) }
            }
            val settledBills = remember(uiState.expenses) {
                uiState.expenses.filter { it.linkedPlace.equals("SETTLEMENT", ignoreCase = true) }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = billsTab == "active",
                    onClick = { billsTab = "active" },
                    label = { Text("Active (${activeBills.size})") },
                    modifier = Modifier.weight(1f).testTag("bills_tab_active")
                )
                FilterChip(
                    selected = billsTab == "settled",
                    onClick = { billsTab = "settled" },
                    label = { Text("Settled (${settledBills.size})") },
                    modifier = Modifier.weight(1f).testTag("bills_tab_settled")
                )
            }
            val displayedBills = if (billsTab == "active") activeBills else settledBills
            if (uiState.expenses.isEmpty() && uiState.settlements.isEmpty()) {
                Text(
                    text = "No bills logged yet. Add the first one.",
                    fontSize = 13.sp,
                    color = tokens.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .padding(top = 10.dp, bottom = 14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (billsTab == "active") {
                        if (uiState.settlements.isNotEmpty()) {
                            Text(
                                text = "Who owes whom",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentText
                            )
                            uiState.settlements.forEach { t ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (tokens.isSunny) tokens.softAccent else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${t.fromName} → ${t.toName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = tokens.text
                                            )
                                            Text(
                                                text = formatMoney(t.amount, uiState.settings.currencySymbol),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = tokens.muted
                                            )
                                        }
                                        FilledTonalButton(
                                            onClick = { viewModel.settleTransfer(t.fromName, t.toName, t.amount) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.testTag("settle_transfer_button")
                                        ) {
                                            Text("Settle up", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = tokens.borderSubtle)
                        } else if (activeBills.isNotEmpty()) {
                            Text(
                                text = "All settled up!",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = tokens.onlineDot
                            )
                        }
                    }

                    if (displayedBills.isEmpty()) {
                        Text(
                            text = if (billsTab == "active") "No active bills yet." else "No settled payments yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted
                        )
                    } else {
                        displayedBills.forEach { exp ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exp.title, style = MaterialTheme.typography.bodyMedium, color = tokens.text)
                                    val placeSuffix = if (exp.linkedPlace.isNotBlank() && !exp.linkedPlace.equals("SETTLEMENT", ignoreCase = true)) {
                                        " · ${exp.linkedPlace}"
                                    } else ""
                                    Text(
                                        text = "${exp.paidBy} paid ${formatMoney(exp.amount, uiState.settings.currencySymbol)}$placeSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteExpense(exp.id) }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete expense",
                                        tint = tokens.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    showBillDialog = false
                    showExpenseDialog = true
                },
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.primary,
                    contentColor = tokens.onPrimary
                ),
                contentPadding = PaddingValues(vertical = 11.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Log bill", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = dismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Close", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
            }
        }
    }

    if (showRecapDialog) {
        WeeklyRecapDialog(
            uiState = uiState,
            checkedBingoCount = checkedTiles.size,
            onDismiss = { showRecapDialog = false }
        )
    }

    if (showInviteCodeCard && activeCrew != null) {
        InviteCodeCardDialog(
            crewName = activeCrew.name,
            inviteCode = activeCrew.inviteCode,
            onCopy = {
                clipboard.setText(AnnotatedString(activeCrew.inviteCode))
            },
            onShare = {
                CrewShareHelper.shareText(
                    context,
                    "Join ${activeCrew.name} on CrewPin",
                    CrewShareHelper.formatCrewInviteShareText(activeCrew.name, activeCrew.inviteCode)
                )
            },
            onDismiss = { showInviteCodeCard = false }
        )
    }

    if (showLeaderboardDialog) {
        CrewLeaderboardDialog(
            uiState = uiState,
            onDismiss = { showLeaderboardDialog = false }
        )
    }

    if (showCreateCrewDialog) {
        CreateCrewDialog(
            defaultCurrency = uiState.settings.currencySymbol,
            onDismiss = { showCreateCrewDialog = false },
            onCreate = { name, cur ->
                viewModel.createCrew(name, cur)
                showCreateCrewDialog = false
            }
        )
    }

    if (showJoinCrewDialog) {
        JoinCrewDialog(
            onDismiss = { showJoinCrewDialog = false },
            onJoin = { code ->
                viewModel.joinCrewByCode(code)
                showJoinCrewDialog = false
            }
        )
    }

    if (showProfileDialog) {
        EditAccountAndProfileDialog(
            settings = uiState.settings,
            canEditCrew = uiState.isCrewAdmin,
            onDismiss = { showProfileDialog = false },
            onSave = { cName, mName, mEmoji, cur, bio, statusLine, pickedPhotoUri, clearPhoto ->
                viewModel.saveAccountProfile(
                    crewName = cName,
                    myName = mName,
                    myEmoji = mEmoji,
                    currency = cur,
                    bio = bio,
                    statusLine = statusLine,
                    pickedPhotoUri = pickedPhotoUri,
                    clearPhoto = clearPhoto
                )
                showProfileDialog = false
            }
        )
    }

    if (showMusicConnectDialog) {
        val crewSpotifyState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
        val crewYouTubeState by viewModel.youTubeAuthState.collectAsStateWithLifecycle()
        val startCrewYouTubeOAuth = rememberYouTubeAccountConnector(viewModel)
        ConnectMusicAccountsDialog(
            currentSettings = uiState.settings,
            currentUserEmail = uiState.currentUserEmail,
            spotifyState = crewSpotifyState,
            youtubeState = crewYouTubeState,
            onConnectSpotifyOAuth = { viewModel.connectSpotifyWithAuth(context) },
            onDisconnectSpotify = { viewModel.disconnectSpotifyAuth() },
            onToggleAutoStreamSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onConnectYouTubeOAuth = startCrewYouTubeOAuth,
            onDisconnectYouTube = { viewModel.disconnectYouTube() },
            onDismiss = { showMusicConnectDialog = false },
            onSave = { spotify, youtube, genres, artists, anthem ->
                viewModel.updateMusicConnections(spotify, youtube, genres, artists, anthem)
                showMusicConnectDialog = false
            }
        )
    }

    if (showAddFriendDialog) {
        AddFriendDialog(
            defaultColor = (uiState.friends.size + 1) % 6,
            onDismiss = { showAddFriendDialog = false },
            onSave = { name, nick, emoji, role, color ->
                viewModel.addFriend(name, nick, emoji, role, color)
                showAddFriendDialog = false
            }
        )
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            members = uiState.memberNames,
            currency = uiState.settings.currencySymbol,
            onDismiss = { showExpenseDialog = false },
            onSave = { title, payer, amount, split, place ->
                viewModel.addExpense(title, payer, amount, split, place)
                showExpenseDialog = false
            }
        )
    }

    if (showStatusDialog) {
        UpdateStatusDialog(
            currentStatus = uiState.settings.presenceStatus,
            currentThought = uiState.settings.noteBubble,
            onDismiss = { showStatusDialog = false },
            onSave = { status, thought ->
                viewModel.updatePresenceStatus(status, thought)
                showStatusDialog = false
            }
        )
    }

    val activeCrewForAdmin = uiState.activeCrew
    if (showAdminDialog && activeCrewForAdmin != null && uiState.isCrewAdmin) {
        CrewAdminDialog(
            crew = activeCrewForAdmin,
            uiState = uiState,
            onDismiss = { showAdminDialog = false },
            onSaveServerConfig = { name, cur -> viewModel.saveCrewServerConfig(name, cur) },
            onRotateInviteCode = { viewModel.regenerateInviteCode() },
            onToggleAdminRole = { targetId, displayName, isFriend, makeAdmin ->
                viewModel.toggleAdminRole(targetId, displayName, isFriend, makeAdmin)
            },
            onKickMember = { targetId, displayName, isFriend ->
                viewModel.kickMember(targetId, displayName, isFriend)
            },
            onBanMember = { targetId, displayName, isFriend ->
                viewModel.banMember(targetId, displayName, isFriend)
            },
            onUnbanMember = { entry -> viewModel.unbanMember(entry) },
            onClearChat = { viewModel.clearActiveCrewChat() },
            onDeleteServer = { viewModel.deleteActiveCrew() }
        )
    }

    val heldProfile = heldMemberTarget
    if (heldProfile != null && uiState.isCrewAdmin) {
        MemberProfileActionSheet(
            target = heldProfile,
            isCreatorViewer = uiState.isCrewOwner,
            onDismiss = { heldMemberTarget = null },
            onToggleAdminRole = { makeAdmin ->
                viewModel.toggleAdminRole(heldProfile.targetId, heldProfile.displayName, heldProfile.isFriendRoster, makeAdmin)
            },
            onKickMember = {
                viewModel.kickMember(heldProfile.targetId, heldProfile.displayName, heldProfile.isFriendRoster)
            },
            onBanMember = {
                viewModel.banMember(heldProfile.targetId, heldProfile.displayName, heldProfile.isFriendRoster)
            }
        )
    }
}

@Composable
private fun CrewFeatureRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    crewIconName: String? = null,
    title: String,
    subtitle: String,
    tileIndex: Int = 0,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = CrewTheme.tokens
    val tileStyle = tokens.tileStyleForIndex(tileIndex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = if (tokens.isSunny) 2.dp else 14.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tokens.isSunny) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tileStyle.background),
                contentAlignment = Alignment.Center
            ) {
                if (crewIconName != null) {
                    CrewIcon(
                        name = crewIconName,
                        contentDescription = null,
                        tint = tileStyle.content,
                        size = 20.dp
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tileStyle.content,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = if (tokens.isSunny) 14.sp else 16.sp
                ),
                fontWeight = if (tokens.isSunny) FontWeight.Bold else FontWeight.Medium,
                color = tokens.text
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = if (tokens.isSunny) 12.sp else 12.sp
                ),
                color = tokens.muted
            )
        }
        if (tokens.isSunny) {
            CrewIcon(
                name = "chevron-right",
                contentDescription = null,
                tint = tokens.navInactiveIcon,
                size = 18.dp
            )
        } else {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateCrewDialog(
    defaultCurrency: String,
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var cur by remember { mutableStateOf(defaultCurrency) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create a New Crew") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Crew Name") },
                    placeholder = { Text("e.g., Night Owls, Barkada") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Currency for Splits", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("₱", "$", "€", "£", "¥").forEach { sym ->
                        FilterChip(selected = cur == sym, onClick = { cur = sym }, label = { Text(sym) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, cur) }, enabled = name.isNotBlank()) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun JoinCrewDialog(
    onDismiss: () -> Unit,
    onJoin: (String) -> Unit
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Join a Crew") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste an invite code (like CREW-AB12CD) or a crewpin://join invite link.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(180) },
                    label = { Text("Invite code or link") },
                    placeholder = { Text("CREW-XXXXXX or crewpin://join...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onJoin(code.trim()) }, enabled = code.trim().length >= 4) { Text("Join") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FriendCard(
    friend: FriendEntity,
    isAdmin: Boolean = false,
    userId: String = "",
    photoUrl: String? = null,
    defaultAvatarChoice: String = "",
    onOpenProfile: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .testTag("friend_card_${friend.id}")
            .then(
                if (onOpenProfile != null || onLongClick != null) {
                    Modifier.combinedClickable(
                        onClick = { onOpenProfile?.invoke() },
                        onLongClick = onLongClick
                    )
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiAvatar(
                emoji = friend.emoji,
                colorIndex = friend.colorIndex,
                photoUri = photoUrl,
                userId = userId,
                displayName = friend.name,
                defaultAvatarChoice = defaultAvatarChoice
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (friend.nickname.isNotBlank()) "${friend.name} (${friend.nickname})" else friend.name,
                    style = MaterialTheme.typography.titleMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TagPill(friend.roleTag, SunsetCoral)
                    if (isAdmin) {
                        TagPill("Admin", ElectricSky)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Remove friend", modifier = Modifier.size(20.dp))
            }
        }
    }
}

// (EditAccountAndProfileDialog lives in AccountAndSettingsComponents.kt)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddFriendDialog(
    defaultColor: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var nick by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("😎") }
    var role by remember { mutableStateOf("Crew") }
    val colorIdx = remember { defaultColor }
    val tokens = CrewTheme.tokens

    CrewSheetDialog(
        onDismiss = onDismiss,
        testTag = "add_friend_sheet"
    ) { dismiss ->
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            CrewSheetDragHandle(modifier = Modifier.padding(bottom = 12.dp))
        }
        Text(
            text = "Add a friend",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = tokens.text
        )
        Spacer(modifier = Modifier.height(12.dp))
        CrewFormField(
            label = "Name",
            value = name,
            onValueChange = { name = it }
        )
        Spacer(modifier = Modifier.height(10.dp))
        CrewFormField(
            label = "Nickname (optional)",
            value = nick,
            onValueChange = { nick = it },
            placeholder = "What do you call them?"
        )
        Text(
            text = "Pick an emoji",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("😎", "🤩", "🍕", "🎧", "🚗", "📸", "😴", "🦉").forEach { e ->
                val selected = emoji == e
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) tokens.softAccent else tokens.background)
                        .border(
                            1.dp,
                            if (selected) tokens.primary else tokens.border,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { emoji = e },
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = e, fontSize = 18.sp)
                }
            }
        }
        Text(
            text = "Tag",
            fontSize = 12.sp,
            color = tokens.muted,
            modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("Crew", "Driver", "Foodie", "DJ", "Photographer", "Always late").forEach { r ->
                val selected = role == r
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) tokens.softAccent else tokens.card)
                        .border(
                            1.dp,
                            if (selected) tokens.softAccent else tokens.border,
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { role = r }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = r,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) tokens.accentText else tokens.muted
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onSave(name, nick, emoji, role, colorIdx) },
            enabled = name.isNotBlank(),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tokens.primary,
                contentColor = tokens.onPrimary
            ),
            contentPadding = PaddingValues(vertical = 11.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        TextButton(
            onClick = dismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = tokens.accentText)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddExpenseDialog(
    members: List<String>,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, List<String>, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var payer by remember { mutableStateOf(members.firstOrNull() ?: "You") }
    var splitSelection by remember { mutableStateOf(members.toSet()) }
    var place by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Shared Bill") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("What was it?") }, placeholder = { Text("e.g., Pizza, Grab ride") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { v -> amountText = v.filter { it.isDigit() || it == '.' } },
                    label = { Text("Amount ($currency)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("Place / note (optional)") },
                    placeholder = { Text("e.g., Corner Ramen") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Paid by", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { m -> FilterChip(selected = payer == m, onClick = { payer = m }, label = { Text(m) }) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Split among (${splitSelection.size})", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = { splitSelection = members.toSet() }) {
                            Text("All", fontSize = 12.sp)
                        }
                        TextButton(onClick = { splitSelection = setOf(payer) }) {
                            Text("Only payer", fontSize = 12.sp)
                        }
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    members.forEach { m ->
                        val selected = m in splitSelection
                        FilterChip(
                            selected = selected,
                            onClick = {
                                splitSelection = if (selected && splitSelection.size > 1) splitSelection - m else splitSelection + m
                            },
                            label = { Text(m) }
                        )
                    }
                }
                val previewAmt = amountText.toDoubleOrNull() ?: 0.0
                if (previewAmt > 0.0 && splitSelection.isNotEmpty()) {
                    val share = previewAmt / splitSelection.size
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${formatMoney(previewAmt, currency)} ÷ ${splitSelection.size} = ${formatMoney(share, currency)} each",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val amt = amountText.toDoubleOrNull() ?: 0.0
            Button(
                onClick = { onSave(title, payer, amt, splitSelection.toList(), place.trim()) },
                enabled = title.isNotBlank() && amt > 0.0 && splitSelection.isNotEmpty()
            ) {
                Text("Save Bill")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
