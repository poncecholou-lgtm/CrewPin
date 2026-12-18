package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Speed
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.service.KeyMonitorService
import com.example.ui.screens.AccountsScreen
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.WalkthroughSimulatorScreen

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_CHAT = "chat"
const val ROUTE_ACCOUNTS = "accounts"
const val ROUTE_ALERTS = "alerts"
const val ROUTE_WALKTHROUGH = "walkthrough"

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_TABS = listOf(
    NavTab(
        route = ROUTE_DASHBOARD,
        label = "Monitor",
        selectedIcon = Icons.Filled.Speed,
        unselectedIcon = Icons.Outlined.Speed,
        testTag = "nav_monitor"
    ),
    NavTab(
        route = ROUTE_CHAT,
        label = "Claude",
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
        testTag = "nav_chat"
    ),
    NavTab(
        route = ROUTE_ACCOUNTS,
        label = "Keys",
        selectedIcon = Icons.Filled.Key,
        unselectedIcon = Icons.Outlined.Key,
        testTag = "nav_keys"
    ),
    NavTab(
        route = ROUTE_ALERTS,
        label = "Alerts",
        selectedIcon = Icons.Filled.Notifications,
        unselectedIcon = Icons.Outlined.Notifications,
        testTag = "nav_alerts"
    )
)

@Composable
fun RelayKeyApp(
    viewModel: RelayKeyViewModel,
    initialTab: String? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val simulationState by viewModel.simulationState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var walkthroughInitialTab by remember { mutableStateOf(0) }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted && uiState.settings.notificationDashboardEnabled) {
            runCatching { KeyMonitorService.start(context) }
        }
    }

    LaunchedEffect(initialTab) {
        if (initialTab == ROUTE_CHAT || initialTab == ROUTE_ACCOUNTS || initialTab == ROUTE_ALERTS) {
            navController.navigate(initialTab) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val navigateToTab: (String) -> Unit = { route ->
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
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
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
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        NAV_TABS.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            uiState = uiState,
                            hasNotificationPermission = hasNotifPermission,
                            onRequestNotificationPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onToggleNotificationDashboard = { enabled ->
                                if (enabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                viewModel.updateSettings { it.copy(notificationDashboardEnabled = enabled) }
                                if (enabled && hasNotifPermission) {
                                    runCatching { KeyMonitorService.start(context) }
                                } else if (!enabled) {
                                    runCatching { KeyMonitorService.stop(context) }
                                }
                            },
                            onToggleAutoRotate = { enabled ->
                                viewModel.updateSettings { it.copy(autoRotateEnabled = enabled) }
                            },
                            onRotateNow = viewModel::rotateNow,
                            onOpenChat = { navigateToTab(ROUTE_CHAT) },
                            onOpenAccounts = { navigateToTab(ROUTE_ACCOUNTS) },
                            onOpenWalkthrough = { tab ->
                                walkthroughInitialTab = tab
                                navController.navigate(ROUTE_WALKTHROUGH) {
                                    launchSingleTop = true
                                }
                            },
                            onClearRotationLog = viewModel::clearRotationLog
                        )
                    }

                    composable(ROUTE_WALKTHROUGH) {
                        WalkthroughSimulatorScreen(
                            simulationState = simulationState,
                            initialTab = walkthroughInitialTab,
                            onBack = { navController.popBackStack() },
                            onRunSimulation = viewModel::runFailoverSimulation,
                            onResetSimulation = viewModel::resetSimulation,
                            onToggleFireRealAlert = viewModel::setSimulationFireRealAlert,
                            onOpenAccounts = {
                                navController.popBackStack()
                                navigateToTab(ROUTE_ACCOUNTS)
                            }
                        )
                    }

                    composable(ROUTE_CHAT) {
                        ChatScreen(
                            uiState = uiState,
                            onSendMessage = viewModel::sendMessage,
                            onRetryLastMessage = viewModel::retryLastMessage,
                            onDismissError = viewModel::dismissChatError,
                            onCreateConversation = viewModel::createNewConversation,
                            onSelectConversation = viewModel::selectConversation,
                            onDeleteConversation = viewModel::deleteConversation,
                            onUpdateModel = viewModel::updateConversationModel,
                            onRotateNow = viewModel::rotateNow,
                            onOpenAccounts = { navigateToTab(ROUTE_ACCOUNTS) }
                        )
                    }

                    composable(ROUTE_ACCOUNTS) {
                        AccountsScreen(
                            uiState = uiState,
                            onAddAccount = viewModel::addAccount,
                            onUpdateAccount = viewModel::updateAccount,
                            onDeleteAccount = viewModel::deleteAccount,
                            onSetActiveAccount = viewModel::setActiveAccount,
                            onTogglePauseAccount = viewModel::togglePauseAccount,
                            onResetQuota = viewModel::resetAccountQuota,
                            onMovePriority = viewModel::movePriority,
                            onVerifyAccount = viewModel::verifyAccount
                        )
                    }

                    composable(ROUTE_ALERTS) {
                        AlertsScreen(
                            uiState = uiState,
                            onUpdateSettings = { transform ->
                                val prevDashboard = uiState.settings.notificationDashboardEnabled
                                viewModel.updateSettings(transform)
                                val updated = transform(uiState.settings)
                                if (updated.notificationDashboardEnabled && !prevDashboard && hasNotifPermission) {
                                    runCatching { KeyMonitorService.start(context) }
                                } else if (!updated.notificationDashboardEnabled && prevDashboard) {
                                    runCatching { KeyMonitorService.stop(context) }
                                }
                            },
                            onSendTestAlert = {
                                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestAlert()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
