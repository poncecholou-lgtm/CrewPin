package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.CrewChatScreen
import com.example.ui.screens.CrewScreen
import com.example.ui.screens.HangoutScreen
import com.example.ui.screens.MapScreen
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
    CrewNavTab(ROUTE_HANGOUT, "Hangout", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_hangout"),
    CrewNavTab(ROUTE_CHAT, "Chat", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
    CrewNavTab(ROUTE_CREW, "Crew", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_crew")
)

@Composable
fun CrewPinApp(
    viewModel: CrewPinViewModel,
    onExitGuestMode: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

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

    val goToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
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
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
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
