package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.prefs.CrewPreferencesRepository
import com.example.data.repository.CrewPinRepository
import com.example.data.repository.GUEST_USER_ID
import com.example.data.repository.GuestCrewPinStore
import com.example.ui.CrewPinApp
import com.example.ui.CrewPinViewModel
import com.example.ui.components.EarlyDevNoticeDialog
import com.example.ui.screens.CrewAuthScreen
import com.example.ui.screens.CrewLoadingSkeleton
import com.example.ui.screens.ProfileSetupScreen
import com.example.ui.theme.MidnightTokens
import com.example.ui.theme.SunnyTokens
import com.example.ui.theme.ThemeTransitionHost
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import java.util.Currency
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingSpotifyCallbackUri by mutableStateOf<Uri?>(null)
    private var pendingCrewInviteCode by mutableStateOf<String?>(null)
    private var pendingOpenRoute by mutableStateOf<String?>(null)

    private fun handleIncomingIntent(incoming: Intent?) {
        val openRoute = incoming?.getStringExtra(com.example.notifications.CrewNotificationHelper.EXTRA_OPEN_ROUTE)
        if (!openRoute.isNullOrBlank()) {
            pendingOpenRoute = openRoute
            incoming.removeExtra(com.example.notifications.CrewNotificationHelper.EXTRA_OPEN_ROUTE)
        }
        val data = incoming?.data ?: return
        if (data.scheme.equals("crewpin", ignoreCase = true)) {
            when (data.host?.lowercase(Locale.US)) {
                "spotify-callback" -> {
                    pendingSpotifyCallbackUri = data
                    incoming.data = null
                }
                "join", "invite" -> {
                    val raw = data.getQueryParameter("code")
                        ?: data.getQueryParameter("invite")
                        ?: data.lastPathSegment
                        ?: data.toString()
                    val code = com.example.ui.CrewShareHelper.extractInviteCode(raw)
                    if (code.isNotBlank()) {
                        pendingCrewInviteCode = code
                    }
                    incoming.data = null
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Read saved theme synchronously before super/first draw so there is zero flash of wrong colors
        val syncPrefs = getSharedPreferences("crewpin_theme_sync", MODE_PRIVATE)
        val initialIsSunny = syncPrefs.getBoolean("is_sunny", true)
        val initialStatusBg = if (initialIsSunny) SunnyTokens.background.toArgb() else MidnightTokens.background.toArgb()
        val initialNavBg = if (initialIsSunny) SunnyTokens.navBg.toArgb() else MidnightTokens.navBg.toArgb()
        enableEdgeToEdge(
            statusBarStyle = if (initialIsSunny) {
                SystemBarStyle.light(initialStatusBg, initialStatusBg)
            } else {
                SystemBarStyle.dark(initialStatusBg)
            },
            navigationBarStyle = if (initialIsSunny) {
                SystemBarStyle.light(initialNavBg, initialNavBg)
            } else {
                SystemBarStyle.dark(initialNavBg)
            }
        )
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        setContent {
            val appPrefsRepo = remember(this) { CrewPreferencesRepository(applicationContext) }
            val initialSettings = remember(appPrefsRepo) { appPrefsRepo.initialSettingsSync() }
            val appSettings by appPrefsRepo.settings.collectAsStateWithLifecycle(initialValue = initialSettings)
            val appScope = rememberCoroutineScope()
            val reduceMotion = remember(this) {
                runCatching {
                    Settings.Global.getFloat(
                        contentResolver,
                        Settings.Global.ANIMATOR_DURATION_SCALE,
                        1f
                    ) == 0f
                }.getOrDefault(false)
            }
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, appSettings.uiScale, appSettings.fontScale) {
                Density(
                    density = (baseDensity.density * appSettings.uiScale.coerceIn(0.85f, 1.25f)),
                    fontScale = (baseDensity.fontScale * appSettings.fontScale.coerceIn(0.85f, 1.30f))
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                val activeCommitCallback = remember { mutableStateOf<(Boolean) -> Unit>({ next ->
                    appScope.launch { appPrefsRepo.setIsSunny(next) }
                }) }
                ThemeTransitionHost(
                    isSunny = appSettings.isSunny,
                    transitionMode = appSettings.transitionMode,
                    reduceMotion = reduceMotion,
                    onCommitTheme = { next -> activeCommitCallback.value(next) }
                ) { activeIsSunny ->
                    SideEffect {
                        val barColor = if (activeIsSunny) SunnyTokens.background.toArgb() else MidnightTokens.background.toArgb()
                        val navColor = if (activeIsSunny) SunnyTokens.navBg.toArgb() else MidnightTokens.navBg.toArgb()
                        enableEdgeToEdge(
                            statusBarStyle = if (activeIsSunny) {
                                SystemBarStyle.light(barColor, barColor)
                            } else {
                                SystemBarStyle.dark(barColor)
                            },
                            navigationBarStyle = if (activeIsSunny) {
                                SystemBarStyle.light(navColor, navColor)
                            } else {
                                SystemBarStyle.dark(navColor)
                            }
                        )
                        val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                        insetsController.isAppearanceLightStatusBars = activeIsSunny
                        insetsController.isAppearanceLightNavigationBars = activeIsSunny
                    }

                    val firebaseAuth = remember(this) {
                        if (FirebaseApp.getApps(this).isNotEmpty()) {
                            runCatching { Firebase.auth }.getOrNull()
                        } else {
                            null
                        }
                    }
                    val currentUser by (firebaseAuth?.authStateFlow() ?: flowOf(null))
                        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)
                    var isGuestMode by rememberSaveable { mutableStateOf(false) }

                    val user = currentUser
                    LaunchedEffect(user?.uid) {
                        if (user != null) isGuestMode = false
                    }

                    val currentVersionCode = BuildConfig.VERSION_CODE
                    var showEarlyDevNotice by remember {
                        mutableStateOf(
                            syncPrefs.getInt("early_dev_notice_seen_version", 0) < currentVersionCode
                        )
                    }
                    if (showEarlyDevNotice) {
                        EarlyDevNoticeDialog(
                            onDismiss = {
                                showEarlyDevNotice = false
                                syncPrefs.edit()
                                    .putBoolean("early_dev_notice_seen", true)
                                    .putInt("early_dev_notice_seen_version", currentVersionCode)
                                    .apply()
                            }
                        )
                    }

                    when {
                        user != null -> {
                            key(user.uid) {
                                val crewViewModel: CrewPinViewModel = viewModel(
                                    key = user.uid,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val sharedRepo = (app as? CrewPinApplication)?.repository
                                                ?: runCatching {
                                                    val db = FirebaseFirestore.getInstance(
                                                        app.getString(R.string.firestore_database_id)
                                                    )
                                                    CrewPinRepository(db)
                                                }.getOrNull()
                                            CrewPinViewModel(
                                                repository = sharedRepo,
                                                currentUserId = user.uid,
                                                initialDisplayName = user.displayName ?: "You",
                                                initialEmail = user.email,
                                                initialGooglePhotoUrl = user.photoUrl?.toString(),
                                                prefsRepo = CrewPreferencesRepository(app),
                                                spotifyTokenVault = com.example.data.music.SpotifyTokenVault(app)
                                            )
                                        }
                                    }
                                )
                                SideEffect {
                                    activeCommitCallback.value = { next ->
                                        crewViewModel.setIsSunny(next)
                                    }
                                }
                                val signedInUiState by crewViewModel.uiState.collectAsStateWithLifecycle()
                                val isSavingProfile by crewViewModel.profileSaveInProgress.collectAsStateWithLifecycle()
                                val signOutScope = rememberCoroutineScope()
                                val credManager = remember(this) { CredentialManager.create(this) }
                                LaunchedEffect(pendingSpotifyCallbackUri) {
                                    val uri = pendingSpotifyCallbackUri ?: return@LaunchedEffect
                                    pendingSpotifyCallbackUri = null
                                    crewViewModel.handleSpotifyAuthCallback(uri)
                                }
                                when {
                                    signedInUiState.isLoading -> {
                                        CrewLoadingSkeleton(modifier = Modifier.fillMaxSize())
                                    }
                                    signedInUiState.needsProfileSetup -> {
                                        ProfileSetupScreen(
                                            initialDisplayName = user.displayName ?: "",
                                            googlePhotoUrl = user.photoUrl?.toString(),
                                            initialInviteCode = pendingCrewInviteCode,
                                            isSaving = isSavingProfile,
                                            errorMessage = signedInUiState.errorMessage,
                                            isSunnySelected = activeIsSunny,
                                            onCheckUsername = { crewViewModel.checkUsernameAvailability(it) },
                                            onContinue = { username, displayName, gender, avatarChoice, initialCrewName, joinInviteCode ->
                                                if (joinInviteCode.isNotBlank()) {
                                                    pendingCrewInviteCode = null
                                                }
                                                crewViewModel.completeProfileSetup(
                                                    username = username,
                                                    displayName = displayName,
                                                    gender = gender,
                                                    avatarChoice = avatarChoice,
                                                    initialCrewName = initialCrewName,
                                                    joinInviteCode = joinInviteCode
                                                )
                                            },
                                            onSignOut = {
                                                signOut(credManager, signOutScope)
                                            }
                                        )
                                    }
                                    else -> {
                                        LaunchedEffect(pendingCrewInviteCode) {
                                            val invite = pendingCrewInviteCode ?: return@LaunchedEffect
                                            pendingCrewInviteCode = null
                                            crewViewModel.joinCrewByCode(invite)
                                        }
                                        CrewPinApp(
                                            viewModel = crewViewModel,
                                            pendingOpenRoute = pendingOpenRoute,
                                            onConsumeOpenRoute = { pendingOpenRoute = null }
                                        )
                                    }
                                }
                            }
                        }

                        isGuestMode -> {
                            key(GUEST_USER_ID) {
                                val guestViewModel: CrewPinViewModel = viewModel(
                                    key = GUEST_USER_ID,
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val symbol = runCatching {
                                                Currency.getInstance(Locale.getDefault()).symbol
                                            }.getOrDefault("$")
                                            CrewPinViewModel(
                                                repository = null,
                                                currentUserId = GUEST_USER_ID,
                                                initialDisplayName = "Guest",
                                                initialEmail = null,
                                                guestStore = GuestCrewPinStore(symbol),
                                                prefsRepo = CrewPreferencesRepository(app),
                                                spotifyTokenVault = com.example.data.music.SpotifyTokenVault(app)
                                            )
                                        }
                                    }
                                )
                                SideEffect {
                                    activeCommitCallback.value = { next ->
                                        guestViewModel.setIsSunny(next)
                                    }
                                }
                                LaunchedEffect(pendingSpotifyCallbackUri) {
                                    val uri = pendingSpotifyCallbackUri ?: return@LaunchedEffect
                                    pendingSpotifyCallbackUri = null
                                    guestViewModel.handleSpotifyAuthCallback(uri)
                                }
                                CrewPinApp(
                                    viewModel = guestViewModel,
                                    onExitGuestMode = { isGuestMode = false },
                                    pendingOpenRoute = pendingOpenRoute,
                                    onConsumeOpenRoute = { pendingOpenRoute = null }
                                )
                            }
                        }

                        else -> {
                            CrewAuthScreen(
                                onAuthSuccess = { isGuestMode = false },
                                onContinueAsGuest = { isGuestMode = true }
                            )
                        }
                    }
                }
            }
        }
    }
}
