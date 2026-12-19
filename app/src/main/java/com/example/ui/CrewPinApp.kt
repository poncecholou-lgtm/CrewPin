package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.network.NetworkConnectivityObserver
import com.example.ui.screens.CrewChatScreen
import com.example.ui.screens.CrewScreen
import com.example.ui.screens.HangoutScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PersistentMiniPlayerBar
import com.example.ui.screens.ProfileAndSettingsOverlay
import com.example.ui.screens.ProfileAvatarTrigger
import com.example.ui.screens.VaultScreen

const val ROUTE_MAP = "crew_map"
const val ROUTE_VAULT = "crew_vault"
const val ROUTE_HANGOUT = "crew_hangout"
const val ROUTE_CHAT = "crew_chat"
const val ROUTE_CREW = "crew_roster"

private data class CrewNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val CREW_TABS = listOf(
    CrewNavTab(ROUTE_MAP, "Map", Icons.Filled.Place, Icons.Outlined.Place, "nav_map"),
    CrewNavTab(ROUTE_VAULT, "Vault", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_vault"),
    CrewNavTab(ROUTE_HANGOUT, "Music", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_hangout"),
    CrewNavTab(ROUTE_CHAT, "Chat", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
    CrewNavTab(ROUTE_CREW, "Crew", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_crew")
)

@Composable
fun CrewPinApp(
    viewModel: CrewPinViewModel,
    onExitGuestMode: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
    val activeAudioMeta by viewModel.activeAudioMeta.collectAsStateWithLifecycle()
    val isOnline by NetworkConnectivityObserver.observeIsOnline(context)
        .collectAsStateWithLifecycle(initialValue = true)
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var showProfileOverlay by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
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

    val backStack by navController.currentBackStackEntryAsState()
    val currentDest = backStack?.destination
    val activeRoute = currentDest?.route ?: ROUTE_MAP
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
                if (!useRail) {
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
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 0.dp
                        ) {
                            CREW_TABS.forEach { tab ->
                                val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { goToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            maxLines = 1,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                        indicatorColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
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
                        Icon(
                            imageVector = Icons.Default.WifiOff,
                            contentDescription = "Offline",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "No internet connection. Connect to Wi-Fi or data to sync & stream.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                // Persistent compact header with global top-right tappable Profile & Settings trigger
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topBarTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ProfileAvatarTrigger(
                        uiState = uiState,
                        onClick = { showProfileOverlay = true }
                    )
                }

                Row(modifier = Modifier.weight(1f)) {
                    if (useRail) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                            CREW_TABS.forEach { tab ->
                                val selected = currentDest?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { goToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_MAP,
                        modifier = Modifier.weight(1f)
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
                            CrewChatScreen(uiState = uiState, viewModel = viewModel)
                        }
                        composable(ROUTE_CREW) {
                            CrewScreen(
                                uiState = uiState,
                                viewModel = viewModel,
                                onExitGuestMode = onExitGuestMode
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
            onExitGuestMode = onExitGuestMode,
            onClose = { showProfileOverlay = false }
        )
    }
}
