package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.BuildConfig
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOut
import com.example.data.prefs.PresenceStatus
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.crewNavTabDescriptors
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.LocalThemeTransition
import com.example.ui.theme.SpotifyGreen
import com.example.ui.theme.ThemePreviewCardPair
import com.example.ui.theme.ThemeTransitionHost
import com.example.ui.theme.ThemeTransitionMode
import com.example.ui.theme.YouTubeRed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import android.provider.Settings
import android.widget.Toast
import androidx.compose.material.icons.filled.Description
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.example.R
import kotlin.math.roundToInt

private val REGION_LABELS = mapOf(
    "us" to "US / Global",
    "ph" to "Philippines",
    "gb" to "UK",
    "kr" to "Korea",
    "jp" to "Japan"
)

private val CHAT_TINT_LABELS = listOf("Default", "Sage", "Slate", "Sand", "Clay", "Rose")

@Composable
private fun presenceDotColor(
    status: PresenceStatus,
    isOnline: Boolean = true
): Color {
    val tokens = CrewTheme.tokens
    if (!isOnline || status == PresenceStatus.OFFLINE) return tokens.muted
    return when (status) {
        PresenceStatus.BUSY -> tokens.liveCoral
        PresenceStatus.SLEEPING -> tokens.accentText
        else -> tokens.onlineDot
    }
}

@Composable
fun ProfileAvatarTrigger(
    uiState: CrewPinUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("top_right_profile_button"),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(34.dp)) {
            EmojiAvatar(
                emoji = uiState.settings.myEmoji,
                colorIndex = 0,
                size = 34.dp,
                photoUri = uiState.settings.profilePhotoUri,
                userId = uiState.currentUserId,
                displayName = uiState.settings.myName,
                defaultAvatarChoice = uiState.settings.defaultAvatarChoice
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(
                        presenceDotColor(
                            status = uiState.settings.presenceStatus,
                            isOnline = !uiState.isGuestMode && uiState.isDeviceOnline
                        )
                    )
                    .border(2.dp, CrewTheme.tokens.background, CircleShape)
            )
        }
    }
}

@Composable
fun ProfileAndSettingsOverlay(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onClose: () -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showMusicDialog by remember { mutableStateOf(false) }
    var showAdminDialog by remember { mutableStateOf(false) }

    AnimatedContent(
        targetState = showSettings,
        transitionSpec = {
            if (targetState) {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(200)) { -it / 6 } + fadeOut(tween(180)))
            } else {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(220)))
                    .togetherWith(slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(180)))
            }
        },
        label = "profile_settings_overlay"
    ) { isSettings ->
        if (isSettings) {
            OrganizedSettingsDialog(
                uiState = uiState,
                viewModel = viewModel,
                onBack = { showSettings = false },
                onCloseAll = onClose,
                onOpenEditProfile = { showEditProfile = true },
                onOpenStatus = { showStatusDialog = true },
                onOpenMusicLinks = { showMusicDialog = true }
            )
        } else {
            ProfileHubDialog(
                uiState = uiState,
                viewModel = viewModel,
                onClose = onClose,
                onOpenSettings = { showSettings = true },
                onOpenEditProfile = { showEditProfile = true },
                onOpenStatus = { showStatusDialog = true },
                onOpenMusicLinks = { showMusicDialog = true },
                onOpenAdminControls = { showAdminDialog = true },
                onLeaveCrew = {
                    viewModel.leaveActiveCrew()
                    onClose()
                }
            )
        }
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

    if (showEditProfile) {
        val editContext = LocalContext.current
        val editScope = rememberCoroutineScope()
        val editCredManager = remember(editContext) { CredentialManager.create(editContext) }
        val spotifyAuthState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
        val isSavingProfile by viewModel.profileSaveInProgress.collectAsStateWithLifecycle()
        EditProfileFullScreen(
            uiState = uiState,
            viewModel = viewModel,
            spotifyConnected = spotifyAuthState.isConnected,
            isSaving = isSavingProfile,
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(editContext) },
            onDisconnectSpotify = { viewModel.disconnectSpotifyAuth() },
            onSignOut = {
                showEditProfile = false
                onClose()
                signOut(editCredManager, editScope)
            },
            onAccountDeleted = {
                showEditProfile = false
                onClose()
            },
            onBack = { showEditProfile = false }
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

    if (showMusicDialog) {
        val dlgContext = LocalContext.current
        val dlgSpotifyState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
        val dlgYouTubeState by viewModel.youTubeAuthState.collectAsStateWithLifecycle()
        val startDialogYouTubeOAuth = rememberYouTubeAccountConnector(viewModel)
        ConnectMusicAccountsDialog(
            currentSettings = uiState.settings,
            currentUserEmail = uiState.currentUserEmail,
            spotifyState = dlgSpotifyState,
            youtubeState = dlgYouTubeState,
            onConnectSpotifyOAuth = { viewModel.connectSpotifyWithAuth(dlgContext) },
            onDisconnectSpotify = { viewModel.disconnectSpotifyAuth() },
            onToggleAutoStreamSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onConnectYouTubeOAuth = startDialogYouTubeOAuth,
            onDisconnectYouTube = { viewModel.disconnectYouTube() },
            onDismiss = { showMusicDialog = false },
            onSave = { spotify, youtube, genres, artists, anthem ->
                viewModel.updateMusicConnections(spotify, youtube, genres, artists, anthem)
                showMusicDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileHubDialog(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onClose: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenMusicLinks: () -> Unit,
    onOpenAdminControls: () -> Unit,
    onLeaveCrew: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    var tabIndex by remember { mutableIntStateOf(0) }
    val settings = uiState.settings
    val handleText = when {
        settings.myUsername.isNotBlank() -> "@${settings.myUsername}"
        !uiState.currentUserEmail.isNullOrBlank() -> "@" + uiState.currentUserEmail.substringBefore("@")
        else -> "@crewpin_member"
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ThemeTransitionHost(
            isSunny = settings.isSunny,
            transitionMode = settings.transitionMode,
            reduceMotion = reduceMotion,
            onCommitTheme = { next -> viewModel.setIsSunny(next) }
        ) { activeIsSunny ->
            val tokens = CrewTheme.tokens
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = tokens.background
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("profile_hub_sheet")
                ) {
                    // Header Banner (Discord-clean flat style)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("profile_hub_close_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CrewIcon(name = "close", contentDescription = "Close profile", size = 24.dp)
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("profile_settings_gear_button")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CrewIcon(name = "settings", contentDescription = "Open settings", size = 24.dp)
                                    }
                                }
                            }
                        }
                    }

                    // Avatar + thought bubble row overlapping banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .offset(y = (-28).dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(76.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(4.dp)
                                    .clickable { onOpenEditProfile() }
                            ) {
                                EmojiAvatar(
                                    emoji = settings.myEmoji,
                                    colorIndex = 0,
                                    size = 68.dp,
                                    photoUri = settings.profilePhotoUri,
                                    userId = uiState.currentUserId,
                                    displayName = settings.myName,
                                    defaultAvatarChoice = settings.defaultAvatarChoice,
                                    isSquareProfile = true
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-2).dp, y = (-2).dp)
                                    .clip(CircleShape)
                                    .background(
                                        presenceDotColor(
                                            status = settings.presenceStatus,
                                            isOnline = !uiState.isGuestMode && uiState.isDeviceOnline
                                        )
                                    )
                                    .border(3.dp, MaterialTheme.colorScheme.background, CircleShape)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenStatus() }
                                .padding(bottom = 2.dp)
                                .testTag("hub_status_bubble_button")
                        ) {
                            Text(
                                text = settings.noteBubble.ifBlank { "Update status…" },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16).dp)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = settings.myName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$handleText • ${settings.presenceStatus.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (settings.bio.isNotBlank()) {
                                Text(
                                    text = settings.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onOpenEditProfile,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("hub_edit_profile_button")
                        ) {
                            CrewIcon(name = "edit", contentDescription = null, size = 18.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit Profile", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = tabIndex,
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.offset(y = (-8).dp)
                    ) {
                        Tab(
                            selected = tabIndex == 0,
                            onClick = { tabIndex = 0 },
                            text = { Text("Main", fontWeight = FontWeight.SemiBold) }
                        )
                        Tab(
                            selected = tabIndex == 1,
                            onClick = { tabIndex = 1 },
                            text = { Text("Activity", fontWeight = FontWeight.SemiBold) }
                        )
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (tabIndex == 0) {
                            // Quick settings row (Spotify-style easy jump)
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column {
                                        SettingsNavRow(
                                            icon = Icons.Outlined.Settings,
                                            title = "Settings & Display",
                                            subtitle = "${if (activeIsSunny) "Sunny" else "Midnight"} • ${(settings.uiScale * 100).roundToInt()}% UI",
                                            onClick = onOpenSettings,
                                            testTag = "hub_open_settings_row"
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        ThemeQuickSwitchMenuRow(
                                            isSunny = activeIsSunny,
                                            testTag = "avatar_menu_theme_switch_row"
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        SettingsNavRow(
                                            icon = Icons.Default.Palette,
                                            title = "Appearance & text size",
                                            subtitle = "Sunny & Midnight, transition, layout",
                                            onClick = onOpenSettings
                                        )
                                        if (uiState.activeCrew != null && uiState.isCrewAdmin) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            SettingsNavRow(
                                                icon = Icons.Default.Shield,
                                                title = "Admin controls",
                                                subtitle = "Invite code, roles, moderation",
                                                onClick = onOpenAdminControls,
                                                testTag = "admin_controls_button"
                                            )
                                        }
                                        if (uiState.activeCrew != null && !uiState.isCrewOwner) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            SettingsNavRow(
                                                icon = Icons.AutoMirrored.Filled.Logout,
                                                title = "Leave crew",
                                                subtitle = uiState.activeCrew.name,
                                                tint = MaterialTheme.colorScheme.error,
                                                onClick = onLeaveCrew,
                                                testTag = "hub_leave_crew_row"
                                            )
                                        }
                                    }
                                }
                            }

                            // Connections (Discord-style Spotify & YouTube rows)
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Connections",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column {
                                            ConnectionRow(
                                                title = "Spotify",
                                                value = settings.spotifyAccount.ifBlank { "Tap to connect" },
                                                connected = settings.spotifyAccount.isNotBlank(),
                                                accent = if (CrewTheme.tokens.isSunny) CrewTheme.tokens.accentText else SpotifyGreen,
                                                onClick = onOpenMusicLinks
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            ConnectionRow(
                                                title = "YouTube",
                                                value = settings.youtubeAccount.ifBlank { "Tap to connect" },
                                                connected = settings.youtubeAccount.isNotBlank(),
                                                accent = if (CrewTheme.tokens.isSunny) CrewTheme.tokens.accentText else YouTubeRed,
                                                onClick = onOpenMusicLinks
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                            val tasteSummary = listOfNotNull(
                                                settings.favoriteGenres.takeIf { it.isNotBlank() },
                                                settings.signatureAnthem.takeIf { it.isNotBlank() }
                                            ).joinToString(" · ")
                                            ConnectionRow(
                                                title = "Your music taste & accounts",
                                                value = tasteSummary.ifBlank { "Vibes, top artists & song on repeat" },
                                                connected = tasteSummary.isNotBlank(),
                                                accent = CrewTheme.tokens.accentText,
                                                onClick = onOpenMusicLinks
                                            )
                                        }
                                    }
                                }
                            }

                            // Crew Snapshot
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = settings.crewName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("${uiState.memories.size} Memories", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("•", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                                            Text("${uiState.jamTracks.size} Songs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("•", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                                            Text("${uiState.quotes.size} Quotes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("•", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
                                            Text("${uiState.spots.size} Spots", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        } else {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column {
                                        if (uiState.activeCrew != null && !uiState.isGuestMode) {
                                            SettingsNavRow(
                                                icon = Icons.Default.ContentCopy,
                                                title = "Copy Crew Invite Code",
                                                subtitle = uiState.activeCrew.inviteCode,
                                                onClick = {
                                                    clipboard.setText(AnnotatedString(uiState.activeCrew.inviteCode))
                                                }
                                            )
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        }
                                        SettingsNavRow(
                                            icon = Icons.Default.Share,
                                            title = "Share Crew Recap",
                                            subtitle = "Send your crew summary anywhere",
                                            onClick = {
                                                CrewShareHelper.shareText(
                                                    context,
                                                    "${settings.crewName} Recap",
                                                    CrewShareHelper.formatFullCrewRecap(uiState)
                                                )
                                            }
                                        )
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                        SettingsNavRow(
                                            icon = Icons.AutoMirrored.Filled.Logout,
                                            title = "Sign Out",
                                            subtitle = uiState.currentUserEmail ?: "",
                                            tint = MaterialTheme.colorScheme.error,
                                            onClick = {
                                                onClose()
                                                signOut(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }

                            if (uiState.crewNotes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Recent Notes",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                items(uiState.crewNotes.take(4).size) { idx ->
                                    val note = uiState.crewNotes[idx]
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "${note.senderEmoji} ${note.senderName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = note.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun OrganizedSettingsDialog(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onBack: () -> Unit,
    onCloseAll: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenStatus: () -> Unit,
    onOpenMusicLinks: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    val settings = uiState.settings

    var query by remember { mutableStateOf("") }
    var showScalePicker by remember { mutableStateOf(false) }
    var showChatTintPicker by remember { mutableStateOf(false) }
    var showRegionPicker by remember { mutableStateOf(false) }
    var showNavCustomizer by remember { mutableStateOf(false) }

    val matches: (String) -> Boolean = { label ->
        query.isBlank() || label.contains(query.trim(), ignoreCase = true)
    }

    Dialog(
        onDismissRequest = onCloseAll,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        ThemeTransitionHost(
            isSunny = settings.isSunny,
            transitionMode = settings.transitionMode,
            reduceMotion = reduceMotion,
            onCommitTheme = { next -> viewModel.setIsSunny(next) }
        ) { activeIsSunny ->
        val settingsController = LocalThemeTransition.current
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .testTag("organized_settings_screen")
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            CrewIcon(name = "back", contentDescription = "Back to profile", size = 24.dp)
                        }
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onCloseAll) {
                            CrewIcon(name = "close", contentDescription = "Close settings", size = 24.dp)
                        }
                    }

                    // Search Bar (Discord style)
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search settings") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search settings") },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("settings_search_input")
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Account Settings
                        val showAccount = matches("account profile photo bio")
                        val showStatus = matches("status mood presence online")
                        val showApps = matches("connected apps spotify youtube music")
                        val showCrew = matches("crew invite code share")
                        if (showAccount || showStatus || showApps || showCrew) {
                            item {
                                SettingsSection(title = "Account Settings") {
                                    if (showAccount) {
                                        SettingsNavRow(
                                            icon = Icons.Default.AccountCircle,
                                            title = "Account & Profile",
                                            subtitle = "${settings.myName} • Photo, bio & emoji",
                                            onClick = onOpenEditProfile
                                        )
                                    }
                                    if (showStatus) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Mood,
                                            title = "Status & Mood",
                                            subtitle = "${settings.presenceStatus.emoji} ${settings.presenceStatus.label}",
                                            onClick = onOpenStatus
                                        )
                                    }
                                    if (showApps) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Link,
                                            title = "Connected Apps",
                                            subtitle = buildString {
                                                val parts = mutableListOf<String>()
                                                if (settings.spotifyAccount.isNotBlank()) parts += "Spotify"
                                                if (settings.youtubeAccount.isNotBlank()) parts += "YouTube"
                                                append(if (parts.isEmpty()) "Link Spotify & YouTube" else parts.joinToString(" • "))
                                            },
                                            onClick = onOpenMusicLinks
                                        )
                                    }
                                    if (showCrew) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Groups,
                                            title = "Crew & Invite Code",
                                            subtitle = uiState.activeCrew?.inviteCode ?: settings.crewName,
                                            onClick = {
                                                uiState.activeCrew?.inviteCode?.let {
                                                    clipboard.setText(AnnotatedString(it))
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Appearance
                        val showAppearance = matches("appearance theme sunny midnight transition ripple fade look")
                        val showSize = matches("ui size text size font smaller bigger scale")
                        val showChatBg = matches("chat background tint wallpaper")
                        val showNav = matches("navigation bar tabs reorder start screen launch")
                        val showCompact = matches("compact layout spacing")
                        val showTips = matches("beginner quick tips guide")
                        if (showAppearance) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Appearance",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CrewTheme.tokens.muted,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = CrewTheme.tokens.card,
                                        border = BorderStroke(1.dp, CrewTheme.tokens.borderSubtle),
                                        modifier = Modifier.testTag("settings_appearance_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = "Choose your look",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = CrewTheme.tokens.text
                                                )
                                                Text(
                                                    text = "You can switch any time. Changes sync to all your devices.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = CrewTheme.tokens.muted
                                                )
                                            }
                                            ThemePreviewCardPair(
                                                isSunnySelected = activeIsSunny,
                                                onSelectTheme = { targetSunny, origin ->
                                                    settingsController.requestThemeChange(targetSunny, origin)
                                                }
                                            )
                                            HorizontalDivider(color = CrewTheme.tokens.borderSubtle)
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    text = "Transition",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = CrewTheme.tokens.text
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    ThemeTransitionMode.entries.forEach { mode ->
                                                        val selected = ThemeTransitionMode.fromStorageKey(settings.transitionMode) == mode
                                                        FilterChip(
                                                            selected = selected,
                                                            onClick = { viewModel.setTransitionMode(mode.storageKey) },
                                                            label = {
                                                                Text(
                                                                    text = mode.label,
                                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                                                )
                                                            },
                                                            modifier = Modifier
                                                                .minimumInteractiveComponentSize()
                                                                .testTag("transition_chip_${mode.storageKey}")
                                                        )
                                                    }
                                                }
                                                if (reduceMotion) {
                                                    Text(
                                                        text = "Reduce motion is on — using a quick 120 ms fade with no spin.",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = CrewTheme.tokens.muted
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (showSize || showChatBg || showNav || showCompact || showTips) {
                            item {
                                SettingsSection(title = "Display") {
                                    if (showSize) {
                                        SettingsNavRow(
                                            icon = Icons.Default.FormatSize,
                                            title = "UI & Text Size",
                                            subtitle = "UI ${(settings.uiScale * 100).roundToInt()}% • Text ${(settings.fontScale * 100).roundToInt()}%",
                                            onClick = { showScalePicker = true },
                                            testTag = "settings_ui_size_row"
                                        )
                                    }
                                    if (showChatBg) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Wallpaper,
                                            title = "Chat Background Tint",
                                            subtitle = CHAT_TINT_LABELS.getOrElse(settings.chatBgPreset) { "Default" },
                                            onClick = { showChatTintPicker = true }
                                        )
                                    }
                                    if (showNav) {
                                        val startLabel = crewNavTabDescriptors()
                                            .firstOrNull { it.route == settings.startRoute }?.label ?: "Chat"
                                        SettingsNavRow(
                                            icon = Icons.Default.Tune,
                                            title = "Navigation Bar",
                                            subtitle = "Starts on $startLabel • ${if (settings.showNavLabels) "Labels on" else "Icon-only"}",
                                            onClick = { showNavCustomizer = true },
                                            testTag = "settings_navigation_row"
                                        )
                                    }
                                    if (showCompact) {
                                        SettingsSwitchRow(
                                            icon = Icons.Default.ViewAgenda,
                                            title = "Compact Layout",
                                            checked = settings.compactCards,
                                            onCheckedChange = { viewModel.setCompactCards(it) }
                                        )
                                    }
                                    if (showTips) {
                                        SettingsSwitchRow(
                                            icon = Icons.Default.TipsAndUpdates,
                                            title = "Quick Tips",
                                            checked = settings.showBeginnerGuide,
                                            onCheckedChange = { show ->
                                                if (show) viewModel.restoreBeginnerGuide() else viewModel.dismissBeginnerGuide()
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Music & Data
                        val showRegion = matches("region hits chart music country")
                        val showCache = matches("cache artwork refresh music")
                        val showRecap = matches("share recap export")
                        val showLogout = matches("sign out logout account")
                        if (showRegion || showCache || showRecap || showLogout) {
                            item {
                                SettingsSection(title = "Music & Data") {
                                    if (showRegion) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Public,
                                            title = "Top Hits Region",
                                            subtitle = REGION_LABELS[settings.preferredHitsRegion] ?: settings.preferredHitsRegion.uppercase(),
                                            onClick = { showRegionPicker = true }
                                        )
                                    }
                                    if (showCache) {
                                        SettingsNavRow(
                                            icon = Icons.Default.CleaningServices,
                                            title = "Refresh Music Cache",
                                            subtitle = "Clear cached song artwork & previews",
                                            onClick = { viewModel.clearMusicArtworkCache() }
                                        )
                                    }
                                    if (showRecap) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Share,
                                            title = "Share Crew Recap",
                                            onClick = {
                                                CrewShareHelper.shareText(
                                                    context,
                                                    "${settings.crewName} Recap",
                                                    CrewShareHelper.formatFullCrewRecap(uiState)
                                                )
                                            }
                                        )
                                    }
                                    if (showLogout) {
                                        SettingsNavRow(
                                            icon = Icons.AutoMirrored.Filled.Logout,
                                            title = "Sign Out",
                                            tint = MaterialTheme.colorScheme.error,
                                            onClick = {
                                                onCloseAll()
                                                signOut(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Legal
                        val showTerms = matches("terms service legal agreement rules")
                        val showPrivacy = matches("privacy policy data location photos voice spotify")
                        if (showTerms || showPrivacy) {
                            item {
                                val uriHandler = LocalUriHandler.current
                                val termsUrl = stringResource(R.string.terms_of_service_url)
                                val privacyUrl = stringResource(R.string.privacy_policy_url)
                                val legalOpenErr = stringResource(R.string.legal_link_open_error)
                                val openLegalLink: (String) -> Unit = { url ->
                                    runCatching { uriHandler.openUri(url) }
                                        .onFailure {
                                            Toast.makeText(context, legalOpenErr, Toast.LENGTH_SHORT).show()
                                        }
                                }
                                SettingsSection(title = stringResource(R.string.legal_section_title)) {
                                    if (showTerms) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Description,
                                            title = stringResource(R.string.terms_of_service),
                                            subtitle = stringResource(R.string.terms_of_service_subtitle),
                                            testTag = "settings_terms_row",
                                            onClick = { openLegalLink(termsUrl) }
                                        )
                                    }
                                    if (showPrivacy) {
                                        SettingsNavRow(
                                            icon = Icons.Default.Shield,
                                            title = stringResource(R.string.privacy_policy),
                                            subtitle = stringResource(R.string.privacy_policy_subtitle),
                                            testTag = "settings_privacy_row",
                                            onClick = { openLegalLink(privacyUrl) }
                                        )
                                    }
                                }
                            }
                        }

                        // About / Media status
                        if (matches("about media status uploads version quality limited")) {
                            item {
                                val mediaSummary = com.example.data.media.CrewMediaUploader.mediaStatusSummary()
                                val lastErr = com.example.data.media.CrewMediaUploader.lastUploadError
                                val subtitleText = if (!lastErr.isNullOrBlank()) {
                                    "$mediaSummary · Last error: $lastErr"
                                } else {
                                    mediaSummary
                                }
                                SettingsSection(title = "About") {
                                    SettingsNavRow(
                                        icon = Icons.Default.Info,
                                        title = "Media status",
                                        subtitle = subtitleText,
                                        testTag = "settings_media_status_row",
                                        onClick = {
                                            Toast.makeText(context, subtitleText, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            }
                        }

                        item {
                            Text(
                                text = "CrewPin v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrewTheme.tokens.muted,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 12.dp)
                                    .testTag("settings_version_footer"),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
    }

    if (showScalePicker) {
        AlertDialog(
            onDismissRequest = { showScalePicker = false },
            title = { Text("UI & Text Size") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("UI Size", style = MaterialTheme.typography.labelLarge)
                            Text("${(settings.uiScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0.88f to "Small", 1.0f to "Normal", 1.10f to "Big", 1.20f to "XL").forEach { (preset, label) ->
                                FilterChip(
                                    selected = kotlin.math.abs(settings.uiScale - preset) < 0.03f,
                                    onClick = { viewModel.setUiScale(preset) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Slider(
                            value = settings.uiScale.coerceIn(0.85f, 1.25f),
                            onValueChange = { viewModel.setUiScale(it) },
                            valueRange = 0.85f..1.25f
                        )
                    }
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Text Size", style = MaterialTheme.typography.labelLarge)
                            Text("${(settings.fontScale * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = settings.fontScale.coerceIn(0.85f, 1.30f),
                            onValueChange = { viewModel.setFontScale(it) },
                            valueRange = 0.85f..1.30f
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showScalePicker = false }) { Text("Done") }
            }
        )
    }

    if (showChatTintPicker) {
        AlertDialog(
            onDismissRequest = { showChatTintPicker = false },
            title = { Text("Chat Background Tint") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CHAT_TINT_LABELS.forEachIndexed { idx, label ->
                        val active = settings.chatBgPreset == idx
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.setChatBgPreset(idx)
                                    showChatTintPicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val swatch = CrewTheme.tokens.chatBgPresets.getOrElse(idx) { Color.Transparent }
                                Surface(
                                    shape = CircleShape,
                                    color = if (swatch == Color.Transparent) MaterialTheme.colorScheme.surfaceContainerHigh else swatch,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.size(22.dp)
                                ) {}
                                Text(label, modifier = Modifier.weight(1f))
                                if (active) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChatTintPicker = false }) { Text("Done") }
            }
        )
    }

    if (showRegionPicker) {
        AlertDialog(
            onDismissRequest = { showRegionPicker = false },
            title = { Text("Top Hits Region") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    REGION_LABELS.forEach { (code, label) ->
                        FilterChip(
                            selected = settings.preferredHitsRegion == code,
                            onClick = {
                                viewModel.setPreferredHitsRegion(code)
                                showRegionPicker = false
                            },
                            label = { Text(label) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRegionPicker = false }) { Text("Done") }
            }
        )
    }

    if (showNavCustomizer) {
        NavigationCustomizerDialog(
            allTabs = crewNavTabDescriptors(),
            currentOrderCsv = settings.navOrderCsv,
            currentStartRoute = settings.startRoute,
            currentShowLabels = settings.showNavLabels,
            currentHiddenCsv = settings.hiddenNavRoutesCsv,
            onSave = { orderCsv, startRoute, showLabels, hiddenCsv ->
                viewModel.setNavigationPrefs(orderCsv, startRoute, showLabels, hiddenCsv)
                showNavCustomizer = false
            },
            onDismiss = { showNavCustomizer = false }
        )
    }
}

@Composable
private fun ThemeQuickSwitchMenuRow(
    isSunny: Boolean,
    testTag: String
) {
    val controller = LocalThemeTransition.current
    val tokens = CrewTheme.tokens
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords = it }
            .pointerInput(controller) {
                detectTapGestures { localOffset ->
                    val origin = coords?.let { c ->
                        if (c.isAttached) c.positionInRoot() + localOffset else null
                    }
                    controller.requestToggleTheme(origin)
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (isSunny) Icons.Default.DarkMode else Icons.Default.LightMode,
            contentDescription = null,
            tint = tokens.accentText,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isSunny) "Switch to Midnight" else "Switch to Sunny",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.text,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = if (isSunny) "Dark and calm look" else "Bright and warm look",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.muted
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    trailingSwatch: Color? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = tint,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingSwatch != null) {
            Surface(
                shape = CircleShape,
                color = trailingSwatch,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(18.dp)
            ) {}
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ConnectionRow(
    title: String,
    value: String,
    connected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.16f),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                if (connected) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Connected", tint = accent, modifier = Modifier.size(15.dp))
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
