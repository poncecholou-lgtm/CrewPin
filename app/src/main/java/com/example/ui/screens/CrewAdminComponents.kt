package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CrewDoc
import com.example.ui.CrewPinUiState
import com.example.ui.theme.CrewTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CrewAdminDialog(
    crew: CrewDoc,
    uiState: CrewPinUiState,
    onDismiss: () -> Unit,
    onSaveServerConfig: (String, String) -> Unit,
    onRotateInviteCode: () -> Unit,
    onToggleAdminRole: (targetId: String, displayName: String, isFriendRoster: Boolean, makeAdmin: Boolean) -> Unit,
    onKickMember: (targetId: String, displayName: String, isFriendRoster: Boolean) -> Unit,
    onBanMember: (targetId: String, displayName: String, isFriendRoster: Boolean) -> Unit,
    onUnbanMember: (bannedEntry: String) -> Unit,
    onClearChat: () -> Unit,
    onDeleteServer: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var serverName by remember(crew.id, crew.name) { mutableStateOf(crew.name) }
    var serverCurrency by remember(crew.id, crew.currencySymbol) { mutableStateOf(crew.currencySymbol) }
    var confirmClearChat by remember { mutableStateOf(false) }
    var confirmDeleteServer by remember { mutableStateOf(false) }
    var pendingBanTarget by remember { mutableStateOf<Triple<String, String, Boolean>?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("crew_admin_dialog"),
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = CrewTheme.tokens.accentText
                            )
                            Text("Admin Controls", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close admin controls")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 640.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Server Settings
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Server Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = serverName,
                                onValueChange = { serverName = it },
                                label = { Text("Crew Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text("Split Currency", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("₱", "$", "€", "£", "¥").forEach { sym ->
                                    FilterChip(
                                        selected = serverCurrency == sym,
                                        onClick = { serverCurrency = sym },
                                        label = { Text(sym) }
                                    )
                                }
                            }
                            Button(
                                onClick = { onSaveServerConfig(serverName, serverCurrency) },
                                enabled = serverName.isNotBlank(),
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("admin_save_server_button")
                            ) {
                                Text("Save Server Settings")
                            }
                        }
                    }

                    // Invite & Access
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Invite & Access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("Active Invite Code", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = crew.inviteCode,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = CrewTheme.tokens.onlineDot
                                    )
                                }
                                Row {
                                    IconButton(onClick = { clipboard.setText(AnnotatedString(crew.inviteCode)) }) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy invite code")
                                    }
                                    OutlinedButton(
                                        onClick = onRotateInviteCode,
                                        modifier = Modifier.testTag("admin_rotate_invite_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rotate Code")
                                    }
                                }
                            }
                        }
                    }

                    // Members & Roles
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Members & Moderation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                            // Creator row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (crew.ownerId == uiState.currentUserId) "${uiState.settings.myName} (You)" else "Crew Creator",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Full server control",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TagPill("CREATOR", CrewTheme.tokens.badgeText)
                            }

                            // Cloud synced members (non-owner)
                            val otherCloudUids = crew.memberUids.filter { it != crew.ownerId }
                            otherCloudUids.forEachIndexed { idx, memberUid ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                val isTargetAdmin = memberUid in crew.adminUids
                                val isSelf = memberUid == uiState.currentUserId
                                val displayName = if (isSelf) {
                                    "${uiState.settings.myName} (You)"
                                } else {
                                    uiState.friends.firstOrNull { it.userId == memberUid }?.name
                                        ?: "Member #${idx + 1} (${memberUid.takeLast(5)})"
                                }
                                MemberModerationRow(
                                    displayName = displayName,
                                    subtitle = if (isTargetAdmin) "Co-Admin • Synced" else "Member • Synced",
                                    isTargetAdmin = isTargetAdmin,
                                    canManageAdminRole = uiState.isCrewOwner && !isSelf,
                                    canModerate = !isSelf && (uiState.isCrewOwner || !isTargetAdmin),
                                    onToggleAdmin = { onToggleAdminRole(memberUid, displayName, false, !isTargetAdmin) },
                                    onKick = { onKickMember(memberUid, displayName, false) },
                                    onBan = { pendingBanTarget = Triple(memberUid, displayName, false) }
                                )
                            }

                            // Guest / Roster members
                            if (uiState.isGuestMode && uiState.friends.isNotEmpty()) {
                                uiState.friends.forEach { friend ->
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    val isTargetAdmin = "LOCAL_ADMIN:${friend.id}" in crew.adminUids
                                    MemberModerationRow(
                                        displayName = "${friend.emoji} ${friend.name}",
                                        subtitle = if (isTargetAdmin) "Co-Admin • ${friend.roleTag}" else friend.roleTag,
                                        isTargetAdmin = isTargetAdmin,
                                        canManageAdminRole = uiState.isCrewOwner,
                                        canModerate = uiState.isCrewOwner || !isTargetAdmin,
                                        onToggleAdmin = { onToggleAdminRole(friend.id, friend.name, true, !isTargetAdmin) },
                                        onKick = { onKickMember(friend.id, friend.name, true) },
                                        onBan = { pendingBanTarget = Triple(friend.id, friend.name, true) }
                                    )
                                }
                            } else if (otherCloudUids.isEmpty()) {
                                Text(
                                    text = "No other synced members yet. Share the invite code to grow your crew.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Banned Users
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Banned Players", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (crew.bannedUids.isEmpty()) {
                                Text(
                                    text = "No banned players.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                crew.bannedUids.forEach { bannedEntry ->
                                    val label = if (bannedEntry.startsWith("LOCAL_BAN:")) {
                                        bannedEntry.removePrefix("LOCAL_BAN:")
                                    } else {
                                        "User (${bannedEntry.takeLast(6)})"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(label, style = MaterialTheme.typography.bodyMedium)
                                        TextButton(onClick = { onUnbanMember(bannedEntry) }) {
                                            Text("Unban")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Moderation & Danger Zone
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CrewTheme.tokens.liveCoral.copy(alpha = 0.08f)),
                        border = BorderStroke(1.dp, CrewTheme.tokens.liveCoral.copy(alpha = 0.35f)),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Server Actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = CrewTheme.tokens.liveCoral)
                            OutlinedButton(
                                onClick = { confirmClearChat = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_clear_chat_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear crew chat", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Clear Crew Chat")
                            }
                            if (uiState.isCrewOwner) {
                                Button(
                                    onClick = { confirmDeleteServer = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("delete_crew_button")
                                ) {
                                    Icon(Icons.Default.DeleteForever, contentDescription = "Delete server", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Delete Server")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (confirmClearChat) {
        AlertDialog(
            onDismissRequest = { confirmClearChat = false },
            title = { Text("Clear Crew Chat?") },
            text = { Text("This deletes all chat messages in ${crew.name}.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearChat = false
                        onClearChat()
                    }
                ) { Text("Clear Chat") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearChat = false }) { Text("Cancel") }
            }
        )
    }

    if (confirmDeleteServer) {
        AlertDialog(
            onDismissRequest = { confirmDeleteServer = false },
            title = { Text("Delete ${crew.name}?") },
            text = { Text("Deleting this crew server removes it permanently and invalidates its invite code.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteServer = false
                        onDeleteServer()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Delete Server") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteServer = false }) { Text("Cancel") }
            }
        )
    }

    pendingBanTarget?.let { (targetId, displayName, isFriend) ->
        AlertDialog(
            onDismissRequest = { pendingBanTarget = null },
            title = { Text("Ban $displayName?") },
            text = { Text("$displayName will be removed from ${crew.name} and blocked from rejoining with an invite code.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingBanTarget = null
                        onBanMember(targetId, displayName, isFriend)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Ban Player") }
            },
            dismissButton = {
                TextButton(onClick = { pendingBanTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MemberModerationRow(
    displayName: String,
    subtitle: String,
    isTargetAdmin: Boolean,
    canManageAdminRole: Boolean,
    canModerate: Boolean,
    onToggleAdmin: () -> Unit,
    onKick: () -> Unit,
    onBan: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isTargetAdmin) {
                    TagPill("ADMIN", CrewTheme.tokens.accentText)
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (canManageAdminRole) {
            IconButton(onClick = onToggleAdmin) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = if (isTargetAdmin) "Demote $displayName from admin" else "Promote $displayName to admin",
                    tint = if (isTargetAdmin) CrewTheme.tokens.accentText else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (canModerate) {
            IconButton(onClick = onKick) {
                Icon(
                    imageVector = Icons.Default.PersonRemove,
                    contentDescription = "Kick $displayName",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onBan) {
                Icon(
                    imageVector = Icons.Default.Block,
                    contentDescription = "Ban $displayName",
                    tint = CrewTheme.tokens.liveCoral
                )
            }
        }
    }
}

data class MemberProfileTarget(
    val targetId: String,
    val displayName: String,
    val emoji: String,
    val isFriendRoster: Boolean,
    val isOwner: Boolean,
    val isAdmin: Boolean
)

fun resolveMemberProfileTarget(
    uiState: CrewPinUiState,
    senderUserId: String,
    senderName: String,
    senderEmoji: String
): MemberProfileTarget? {
    val crew = uiState.activeCrew ?: return null
    val isSelf = if (uiState.isGuestMode) {
        senderName == uiState.settings.myName
    } else {
        (senderUserId.isNotBlank() && senderUserId == uiState.currentUserId) ||
            (senderUserId.isBlank() && senderName == uiState.settings.myName)
    }
    if (isSelf) return null

    if (!uiState.isGuestMode && senderUserId.isNotBlank() && senderUserId in crew.memberUids) {
        return MemberProfileTarget(
            targetId = senderUserId,
            displayName = senderName.ifBlank { "Member" },
            emoji = senderEmoji.ifBlank { "😄" },
            isFriendRoster = false,
            isOwner = senderUserId == crew.ownerId,
            isAdmin = senderUserId == crew.ownerId || senderUserId in crew.adminUids
        )
    }

    val matchedFriend = uiState.friends.firstOrNull {
        (senderUserId.isNotBlank() && it.id == senderUserId) || it.name == senderName
    } ?: return null

    return MemberProfileTarget(
        targetId = matchedFriend.id,
        displayName = matchedFriend.name,
        emoji = matchedFriend.emoji.ifBlank { senderEmoji.ifBlank { "😄" } },
        isFriendRoster = true,
        isOwner = false,
        isAdmin = "LOCAL_ADMIN:${matchedFriend.id}" in crew.adminUids
    )
}

@Composable
fun MemberProfileActionSheet(
    target: MemberProfileTarget,
    isCreatorViewer: Boolean,
    onDismiss: () -> Unit,
    onToggleAdminRole: (makeAdmin: Boolean) -> Unit,
    onKickMember: () -> Unit,
    onBanMember: () -> Unit
) {
    var confirmBan by remember { mutableStateOf(false) }
    val canModerateTarget = !target.isOwner && (isCreatorViewer || !target.isAdmin)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.CrewTheme.tokens.overlayScrim)
                .clickable(onClick = onDismiss),
            contentAlignment = if (confirmBan) Alignment.Center else Alignment.BottomCenter
        ) {
            if (confirmBan) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 480.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Ban ${target.displayName}?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${target.displayName} will be removed and blocked from rejoining until unbanned.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { confirmBan = false }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    confirmBan = false
                                    onBanMember()
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Ban")
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable(enabled = false) {}
                        .testTag("member_action_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            EmojiAvatar(emoji = target.emoji, colorIndex = (target.displayName.hashCode() and 0x7fffffff) % 6, size = 44.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = target.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (target.isOwner) {
                                        TagPill("CREATOR", CrewTheme.tokens.badgeText)
                                    } else if (target.isAdmin) {
                                        TagPill("ADMIN", CrewTheme.tokens.accentText)
                                    }
                                }
                                Text(
                                    text = if (target.isFriendRoster) "Crew roster member" else "Synced crew member",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        if (isCreatorViewer && !target.isOwner) {
                            SheetActionRow(
                                icon = Icons.Default.Shield,
                                label = if (target.isAdmin) "Remove Admin Role" else "Make Co-Admin",
                                tint = if (target.isAdmin) MaterialTheme.colorScheme.onSurface else CrewTheme.tokens.accentText,
                                testTag = "member_action_toggle_admin",
                                onClick = {
                                    onToggleAdminRole(!target.isAdmin)
                                    onDismiss()
                                }
                            )
                        }

                        if (canModerateTarget) {
                            SheetActionRow(
                                icon = Icons.Default.PersonRemove,
                                label = "Kick ${target.displayName}",
                                tint = MaterialTheme.colorScheme.onSurface,
                                testTag = "member_action_kick",
                                onClick = {
                                    onKickMember()
                                    onDismiss()
                                }
                            )
                            SheetActionRow(
                                icon = Icons.Default.Block,
                                label = "Ban ${target.displayName}",
                                tint = MaterialTheme.colorScheme.error,
                                testTag = "member_action_ban",
                                onClick = { confirmBan = true }
                            )
                        } else {
                            Text(
                                text = "Only the crew creator can moderate another admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
fun SheetActionRow(
    crewIconName: String,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CrewIcon(name = crewIconName, contentDescription = null, tint = tint, size = 20.dp)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}

