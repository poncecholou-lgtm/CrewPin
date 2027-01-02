package com.example.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.navigation.NavBackStackEntry
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.network.NetworkConnectivityObserver
import com.example.ui.screens.CrewCenteredDialog
import com.example.ui.screens.CrewChatScreen
import com.example.ui.screens.CrewIcon
import com.example.ui.screens.CrewScreen
import com.example.ui.screens.HangoutScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.NavTabDescriptor
import com.example.ui.screens.PersistentMiniPlayerBar
import com.example.ui.screens.ProfileAndSettingsOverlay
import com.example.ui.screens.ProfileAvatarTrigger
import com.example.ui.screens.QuickJumpDialog
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOut
import com.example.ui.screens.EditProfileFullScreen
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.LocalThemeTransition
import com.example.ui.theme.ThemeQuickToggleButton

const val ROUTE_MAP = "crew_map"
const val ROUTE_VAULT = "crew_vault"
const val ROUTE_HANGOUT = "crew_hangout"
const val ROUTE_CHAT = "crew_chat"
const val ROUTE_CREW = "crew_roster"

private data class CrewNavTab(
    val route: String,
    val label: String,
    val iconName: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val CREW_TABS = listOf(
    CrewNavTab(ROUTE_CHAT, "Chat", "nav-chat", Icons.Rounded.ChatBubbleOutline, Icons.Outlined.ChatBubbleOutline, "nav_chat"),
    CrewNavTab(ROUTE_MAP, "Map", "nav-map", Icons.Rounded.Place, Icons.Outlined.Place, "nav_map"),
    CrewNavTab(ROUTE_HANGOUT, "Music", "nav-music", Icons.Rounded.MusicNote, Icons.Outlined.MusicNote, "nav_hangout"),
    CrewNavTab(ROUTE_VAULT, "Vault", "nav-vault", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_vault"),
    CrewNavTab(ROUTE_CREW, "Crew", "nav-crew", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_crew")
)

fun crewNavTabDescriptors(): List<NavTabDescriptor> =
    CREW_TABS.map { NavTabDescriptor(it.route, it.label, it.selectedIcon) }

@Composable
fun CrewPinApp(
    viewModel: CrewPinViewModel,
    pendingOpenRoute: String? = null,
    onConsumeOpenRoute: () -> Unit = {}
) {
    val context = LocalContext.current
    LaunchedEffect(context, viewModel) {
        viewModel.bindAppContext(context)
    }
    val haptic = LocalHapticFeedback.current
    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingUndoMessage by viewModel.pendingUndoMessage.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
    val activeAudioMeta by viewModel.activeAudioMeta.collectAsStateWithLifecycle()
    val isOnline by NetworkConnectivityObserver.observeIsOnline(context)
        .collectAsStateWithLifecycle(initialValue = true)
    LaunchedEffect(isOnline) {
        viewModel.setAppOnline(isOnline, context.applicationContext)
    }
    val spotifyAuthState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
    val memberProfileTarget by viewModel.memberProfileTarget.collectAsStateWithLifecycle()
    val profileSaveInProgress by viewModel.profileSaveInProgress.collectAsStateWithLifecycle()
    val appScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestIsOnline by rememberUpdatedState(isOnline)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    viewModel.setAppForeground(true)
                    viewModel.syncPublicProfileSnapshot(isOnline = latestIsOnline)
                }
                Lifecycle.Event.ON_STOP -> {
                    viewModel.setAppForeground(false)
                    viewModel.syncPublicProfileSnapshot(isOnline = false)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showProfileOverlay by remember { mutableStateOf(false) }
    var showEditProfileDirect by remember { mutableStateOf(false) }
    var showQuickJump by remember { mutableStateOf(false) }
    var showNewNoteFromStopped by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage, pendingUndoMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            val offerUndo = pendingUndoMessage != null && msg == "Message deleted"
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (offerUndo) "Undo" else null,
                duration = if (offerUndo) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (offerUndo && result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteChatMessage()
            } else if (offerUndo) {
                viewModel.clearPendingUndo()
            }
            viewModel.consumeSnackbar()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        val err = uiState.errorMessage
        if (err != null) {
            snackbarHostState.showSnackbar(err)
            viewModel.consumeError()
        }
    }

    val settings = uiState.settings
    val tabByRoute = remember { CREW_TABS.associateBy { it.route } }
    val resolvedStartRoute = remember(settings.startRoute) {
        if (settings.startRoute in tabByRoute) settings.startRoute else ROUTE_CHAT
    }
    val activeTabs = remember(settings.navOrderCsv, settings.hiddenNavRoutesCsv, resolvedStartRoute) {
        val orderedRoutes = settings.navOrderCsv.split(",").map { it.trim() }.filter { it in tabByRoute }
        val missingRoutes = CREW_TABS.map { it.route }.filterNot { it in orderedRoutes }
        val fullOrdered = (orderedRoutes + missingRoutes).distinct().mapNotNull { tabByRoute[it] }
        val hiddenSet = settings.hiddenNavRoutesCsv.split(",").map { it.trim() }.filter { it != resolvedStartRoute }.toSet()
        val visible = fullOrdered.filterNot { it.route in hiddenSet }
        if (visible.size >= 3) visible else fullOrdered
    }

    val backStack by navController.currentBackStackEntryAsState()
    val currentDest = backStack?.destination
    val activeRoute = currentDest?.route ?: resolvedStartRoute
    LaunchedEffect(activeRoute, uiState.activeCrew?.id) {
        viewModel.setActiveRoute(activeRoute)
        when (activeRoute) {
            ROUTE_CHAT -> viewModel.markActiveCrewChatRead()
            ROUTE_MAP -> viewModel.markActiveCrewMapSeen()
            ROUTE_CREW -> viewModel.markActiveCrewBillsSeen()
        }
    }
    LaunchedEffect(activeRoute, uiState.visibleChatMessages.size, uiState.pings.size) {
        when (activeRoute) {
            ROUTE_CHAT -> if (uiState.unreadChatCount > 0) viewModel.markActiveCrewChatRead()
            ROUTE_MAP -> if (uiState.unreadMapCount > 0) viewModel.markActiveCrewMapSeen()
        }
    }
    val navBadges = remember(uiState.unreadChatCount, uiState.unreadMapCount, uiState.unsettledBillsCount) {
        mapOf(
            ROUTE_CHAT to uiState.unreadChatCount,
            ROUTE_MAP to uiState.unreadMapCount,
            ROUTE_CREW to uiState.unsettledBillsCount
        )
    }
    val topBarTitle = when (activeRoute) {
        ROUTE_MAP -> uiState.settings.crewName
        ROUTE_VAULT -> "Vault"
        ROUTE_HANGOUT -> "Music"
        ROUTE_CHAT -> "${uiState.settings.crewName} Chat"
        ROUTE_CREW -> "Crew"
        else -> "CrewPin"
    }

    val goToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingOpenRoute) {
        val target = when (pendingOpenRoute) {
            com.example.notifications.CrewNotificationHelper.OPEN_ROUTE_CHAT -> ROUTE_CHAT
            com.example.notifications.CrewNotificationHelper.OPEN_ROUTE_MAP -> ROUTE_MAP
            else -> null
        }
        if (target != null) {
            goToTab(target)
            onConsumeOpenRoute()
        }
    }

    val showMiniPlayer = (audioState.isPlaying || audioState.isBuffering) &&
        (activeAudioMeta != null || uiState.nowPlaying != null)
    val miniTitle = activeAudioMeta?.title?.takeIf { it.isNotBlank() }
        ?: uiState.nowPlaying?.title.orEmpty()
    val miniArtist = activeAudioMeta?.artist?.takeIf { it.isNotBlank() }
        ?: uiState.nowPlaying?.artist.orEmpty()
    val miniArtwork = activeAudioMeta?.artworkUrl

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AnimatedVisibility(visible = showMiniPlayer) {
                        PersistentMiniPlayerBar(
                            title = miniTitle,
                            artist = miniArtist,
                            artworkUrl = miniArtwork,
                            audioState = audioState,
                            onTogglePlayPause = { viewModel.stopAudioPreview() },
                            onNext = if (uiState.jamTracks.size > 1) {
                                { viewModel.playNextLiveTrack(context) }
                            } else null,
                            onClose = { viewModel.stopAudioPreview() },
                            onOpenSoundtrip = { goToTab(ROUTE_HANGOUT) }
                        )
                    }
                    if (!useRail) {
                        CrewAnimatedBottomNav(
                            tabs = activeTabs,
                            activeRoute = activeRoute,
                            badgeCounts = navBadges,
                            showLabels = settings.showNavLabels,
                            reduceMotion = reduceMotion,
                            onSelectTab = { route ->
                                if (route != activeRoute) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    goToTab(route)
                                }
                            }
                        )
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                AnimatedVisibility(visible = !isOnline) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("offline_status_banner"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CrewIcon(
                            name = "offline",
                            contentDescription = "Offline",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            size = 16.dp
                        )
                        Text(
                            text = "No internet connection. Connect to Wi-Fi or data to sync & stream.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                // Header matching reference screenshots: padding 16/16/8, title left (17 bold), search (20) + 10 gap + avatar (34) right
                // Sunny Map overlays its own "Map" title and "Synced" pill directly over the top edge of the map canvas.
                if (!(CrewTheme.tokens.isSunny && activeRoute == ROUTE_MAP)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(CrewTheme.tokens.background)
                            .padding(start = 16.dp, end = 9.dp, top = 8.dp, bottom = 0.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp)
                        ) {
                            AnimatedContent(
                                targetState = topBarTitle,
                                transitionSpec = {
                                    if (reduceMotion) {
                                        fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                                    } else {
                                        fadeIn(tween(200, delayMillis = 60, easing = FastOutSlowInEasing))
                                            .togetherWith(fadeOut(tween(90)))
                                    }
                                },
                                label = "top_bar_title"
                            ) { title ->
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CrewTheme.tokens.text,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showQuickJump = true },
                                modifier = Modifier.testTag("quick_jump_button")
                            ) {
                                CrewIcon(
                                    name = "search",
                                    contentDescription = "Quick jump",
                                    tint = CrewTheme.tokens.muted,
                                    size = 20.dp
                                )
                            }
                            Spacer(modifier = Modifier.width(0.dp))
                            ProfileAvatarTrigger(
                                uiState = uiState,
                                onClick = { showProfileOverlay = true }
                            )
                        }
                    }
                }

                // One-time banner for existing users introducing Sunny vs Midnight
                val showNewLookBanner = !uiState.isGuestMode &&
                    !uiState.needsProfileSetup &&
                    uiState.profile != null &&
                    !uiState.settings.welcomeBannerShown &&
                    !uiState.settings.themePicked
                AnimatedVisibility(
                    visible = showNewLookBanner,
                    enter = fadeIn(tween(220)) + expandVertically(),
                    exit = fadeOut(tween(180)) + shrinkVertically()
                ) {
                    val tokens = CrewTheme.tokens
                    val transitionController = LocalThemeTransition.current
                    var switchBtnCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .testTag("new_look_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.softAccent
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "We have a new look",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentText
                                )
                                Text(
                                    text = "Prefer the dark one?",
                                    fontSize = 12.sp,
                                    color = tokens.accentText
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { viewModel.keepSunnyFromBanner() },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tokens.primary,
                                        contentColor = tokens.onPrimary
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("banner_keep_sunny_button")
                                ) {
                                    Text(
                                        text = "Keep Sunny",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        val origin = switchBtnCoords?.let { c ->
                                            if (c.isAttached) {
                                                c.positionInRoot() + Offset(c.size.width / 2f, c.size.height / 2f)
                                            } else null
                                        }
                                        transitionController.requestThemeChange(false, origin)
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = tokens.card,
                                        contentColor = tokens.text
                                    ),
                                    border = BorderStroke(1.dp, tokens.primary.copy(alpha = 0.25f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .onGloballyPositioned { switchBtnCoords = it }
                                        .testTag("banner_switch_midnight_button")
                                ) {
                                    Text(
                                        text = "Use Midnight",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.weight(1f)) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            activeTabs.forEach { tab ->
                                val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                val badgeCount = if (selected) 0 else (navBadges[tab.route] ?: 0)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { goToTab(tab.route) },
                                    icon = {
                                        Box(contentAlignment = Alignment.Center) {
                                            CrewIcon(
                                                name = tab.iconName,
                                                contentDescription = tab.label,
                                                size = 20.dp,
                                                tint = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                            if (badgeCount > 0) {
                                                NavBadgePill(
                                                    count = badgeCount,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .offset(x = 12.dp, y = (-7).dp)
                                                        .testTag("${tab.testTag}_badge")
                                                )
                                            }
                                        }
                                    },
                                    label = if (settings.showNavLabels) {
                                        { Text(tab.label, maxLines = 1) }
                                    } else null,
                                    alwaysShowLabel = settings.showNavLabels,
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    val tabOrderMap = remember(activeTabs) {
                        activeTabs.mapIndexed { idx, tab -> tab.route to idx }.toMap()
                    }
                    // Clean fade-through tab switch: the old screen fades out in place first,
                    // then the new screen fades in with a small directional slide.
                    // This stops two full screens from overlapping at the same time.
                    val tabDirection: AnimatedContentTransitionScope<NavBackStackEntry>.() -> Int = {
                        val fromIdx = tabOrderMap[initialState.destination.route] ?: 0
                        val toIdx = tabOrderMap[targetState.destination.route] ?: 0
                        if (toIdx >= fromIdx) 1 else -1
                    }
                    val tabEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
                        if (reduceMotion) {
                            fadeIn(tween(0))
                        } else {
                            val dir = tabDirection()
                            fadeIn(tween(210, delayMillis = 70, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(
                                    animationSpec = tween(290, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> (fullWidth * 0.06f).toInt() * dir }
                                )
                        }
                    }
                    val tabExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
                        if (reduceMotion) fadeOut(tween(0)) else fadeOut(tween(100, easing = FastOutSlowInEasing))
                    }
                    NavHost(
                        navController = navController,
                        startDestination = resolvedStartRoute,
                        modifier = Modifier.weight(1f),
                        enterTransition = tabEnter,
                        exitTransition = tabExit,
                        popEnterTransition = tabEnter,
                        popExitTransition = tabExit
                    ) {
                        composable(ROUTE_MAP) {
                            MapScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onJumpToVault = { goToTab(ROUTE_VAULT) }
                            )
                        }
                        composable(ROUTE_VAULT) {
                            VaultScreen(uiState = uiState, viewModel = viewModel)
                        }
                        composable(ROUTE_HANGOUT) {
                            HangoutScreen(uiState = uiState, viewModel = viewModel)
                        }
                        composable(ROUTE_CHAT) {
                            CrewChatScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenMap = { goToTab(ROUTE_MAP) }
                            )
                        }
                        composable(ROUTE_CREW) {
                            CrewScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onOpenVault = { goToTab(ROUTE_VAULT) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileOverlay) {
        ProfileAndSettingsOverlay(
            uiState = uiState,
            viewModel = viewModel,
            onClose = { showProfileOverlay = false }
        )
    }

    val activeMemberTarget = memberProfileTarget
    if (activeMemberTarget != null) {
        MemberProfileScreen(
            target = activeMemberTarget,
            uiState = uiState,
            viewModel = viewModel,
            reduceMotion = reduceMotion,
            onDismiss = { viewModel.closeMemberProfile() },
            onEditOwnProfile = {
                viewModel.closeMemberProfile()
                showEditProfileDirect = true
            },
            onMessageMember = { displayName ->
                viewModel.closeMemberProfile()
                viewModel.requestDraftChatMention(displayName)
                goToTab(ROUTE_CHAT)
            },
            onPlanWithMember = {
                viewModel.closeMemberProfile()
                goToTab(ROUTE_CREW)
            },
            onViewOnMap = { userId ->
                viewModel.closeMemberProfile()
                viewModel.requestFocusMemberOnMap(userId)
                goToTab(ROUTE_MAP)
            }
        )
    }

    if (showEditProfileDirect) {
        EditProfileFullScreen(
            uiState = uiState,
            viewModel = viewModel,
            spotifyConnected = spotifyAuthState.isConnected,
            isSaving = profileSaveInProgress,
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onDisconnectSpotify = { viewModel.disconnectSpotifyAuth() },
            onSignOut = {
                showEditProfileDirect = false
                signOut(credentialManager, appScope)
            },
            onAccountDeleted = {
                showEditProfileDirect = false
            },
            onBack = { showEditProfileDirect = false }
        )
    }

    if (showQuickJump) {
        QuickJumpDialog(
            uiState = uiState,
            viewModel = viewModel,
            onNavigateRoute = { route -> goToTab(route) },
            onOpenSettings = { showProfileOverlay = true },
            onDismiss = { showQuickJump = false }
        )
    }

    if (spotifyAuthState.showStoppedListeningSheet) {
        val lastTrack = spotifyAuthState.lastPlayedTrack
        val sheetTokens = CrewTheme.tokens
        CrewCenteredDialog(
            onDismiss = { viewModel.dismissStoppedListeningSheet() },
            testTag = "stopped_listening_sheet"
        ) { dismiss ->
            CrewIcon(
                name = "listening",
                contentDescription = null,
                size = 24.dp,
                tint = sheetTokens.accentText
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Stopped listening",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = sheetTokens.text
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (lastTrack != null) {
                    "Your note is dimmed to \"Last played: ${lastTrack.title}, ${lastTrack.artist}\"."
                } else {
                    "Your listening note has paused and is dimmed to Last played."
                },
                fontSize = 13.sp,
                color = sheetTokens.muted
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { viewModel.clearMyActiveNote() },
                    modifier = Modifier.testTag("stopped_delete_note_button")
                ) {
                    Text("Delete note", color = sheetTokens.liveCoral)
                }
                Button(
                    onClick = {
                        dismiss()
                        showNewNoteFromStopped = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sheetTokens.primary,
                        contentColor = sheetTokens.onPrimary
                    ),
                    modifier = Modifier.testTag("stopped_leave_new_note_button")
                ) {
                    Text("Leave a new note")
                }
            }
        }
    }

    if (showNewNoteFromStopped) {
        val noteMusicPickerState by viewModel.noteMusicPickerState.collectAsStateWithLifecycle()
        val noteAudioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
        com.example.ui.screens.InstagramNoteComposerDialog(
            authorName = uiState.settings.myName,
            authorEmoji = uiState.settings.myEmoji,
            authorPhotoUri = uiState.settings.profilePhotoUri,
            initialText = "",
            initialCategory = "Life",
            currentStatus = uiState.settings.presenceStatus,
            members = uiState.memberNames,
            spotifyState = spotifyAuthState,
            musicPickerState = noteMusicPickerState,
            audioState = noteAudioState,
            onOpenMusicPicker = { viewModel.loadNoteSongSuggestions() },
            onSearchSongs = { viewModel.searchNoteSongs(it) },
            onPreviewSong = { viewModel.toggleNoteSongPreview(it) },
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onToggleSpotifyAutoSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onRefreshSpotify = { viewModel.refreshSpotifyNowPlaying(manual = true) },
            onDismiss = {
                viewModel.stopAudioPreview()
                showNewNoteFromStopped = false
            },
            onShareNote = { text, category, author, status ->
                viewModel.stopAudioPreview()
                viewModel.shareNote(category, text, author, status)
                showNewNoteFromStopped = false
            }
        )
    }
}

@Composable
private fun CrewAnimatedBottomNav(
    tabs: List<CrewNavTab>,
    activeRoute: String,
    badgeCounts: Map<String, Int>,
    showLabels: Boolean,
    reduceMotion: Boolean,
    onSelectTab: (String) -> Unit
) {
    val activeIndex = tabs.indexOfFirst { it.route == activeRoute }.coerceAtLeast(0)
    val tokens = CrewTheme.tokens
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(tokens.navBg)
    ) {
        HorizontalDivider(thickness = 1.dp, color = tokens.border)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 10.dp)
        ) {
            val tabCount = tabs.size.coerceAtLeast(1)
            val slotWidth = maxWidth / tabCount
            val pillWidth = 56.dp.coerceAtMost(slotWidth - 8.dp)
            val targetOffset = slotWidth * activeIndex + (slotWidth - pillWidth) / 2
            val pillOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = if (reduceMotion) tween(0) else tween(300, easing = FastOutSlowInEasing),
                label = "nav_pill_slide"
            )

            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(pillWidth)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(tokens.softAccent)
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                tabs.forEach { tab ->
                    val isSelected = tab.route == activeRoute
                    val iconScale = remember { Animatable(1f) }
                    LaunchedEffect(isSelected) {
                        if (isSelected && !reduceMotion) {
                            iconScale.snapTo(1f)
                            iconScale.animateTo(
                                targetValue = 1.28f,
                                animationSpec = tween(140, easing = FastOutSlowInEasing)
                            )
                            iconScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        } else {
                            iconScale.snapTo(1f)
                        }
                    }

                    val activeTint = tokens.accentText
                    val inactiveTint = tokens.navInactiveIcon
                    val tint = if (isSelected) activeTint else inactiveTint

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(15.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = tokens.primary.copy(alpha = 0.22f)),
                                role = Role.Tab,
                                onClick = { onSelectTab(tab.route) }
                            )
                            .semantics { selected = isSelected }
                            .height(if (showLabels) 52.dp else 48.dp)
                            .testTag(tab.testTag),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        val badgeCount = if (isSelected) 0 else (badgeCounts[tab.route] ?: 0)
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(
                                name = tab.iconName,
                                contentDescription = tab.label,
                                tint = tint,
                                size = 20.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = iconScale.value
                                    scaleY = iconScale.value
                                }
                            )
                            if (badgeCount > 0) {
                                NavBadgePill(
                                    count = badgeCount,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = (-2).dp, y = 2.dp)
                                        .testTag("${tab.testTag}_badge")
                                )
                            }
                        }
                        if (showLabels) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                lineHeight = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBadgePill(
    count: Int,
    modifier: Modifier = Modifier
) {
    val label = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .height(16.dp)
            .widthIn(min = 16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onError,
            fontSize = 9.sp,
            lineHeight = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}