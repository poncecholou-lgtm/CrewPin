package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.authStateFlow
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CrewPreferencesRepository
import com.example.data.prefs.CrewSettings
import com.example.data.repository.CrewPinRepository
import com.example.data.repository.GUEST_USER_ID
import com.example.data.repository.GuestCrewPinStore
import com.example.ui.CrewPinApp
import com.example.ui.CrewPinViewModel
import com.example.ui.screens.CrewAuthScreen
import com.example.ui.theme.CrewPinTheme
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOut
import com.example.ui.screens.ProfileSetupScreen
import kotlinx.coroutines.flow.flowOf
import java.util.Currency
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingSpotifyCallbackUri by mutableStateOf<Uri?>(null)

    private fun handleIncomingSpotifyIntent(incoming: Intent?) {
        val data = incoming?.data ?: return
        if (data.scheme == "crewpin" && data.host == "spotify-callback") {
            pendingSpotifyCallbackUri = data
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingSpotifyIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingSpotifyIntent(intent)
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }
        setContent {
            val appPrefsRepo = remember(this) { CrewPreferencesRepository(applicationContext) }
            val appSettings by appPrefsRepo.settings.collectAsStateWithLifecycle(initialValue = CrewSettings())
            val useDarkTheme = when (appSettings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, appSettings.uiScale, appSettings.fontScale) {
                Density(
                    density = (baseDensity.density * appSettings.uiScale.coerceIn(0.85f, 1.25f)),
                    fontScale = (baseDensity.fontScale * appSettings.fontScale.coerceIn(0.85f, 1.30f))
                )
            }
            CompositionLocalProvider(LocalDensity provides scaledDensity) {
            CrewPinTheme(
                darkTheme = useDarkTheme,
                backgroundStyle = appSettings.backgroundStyle,
                accentColorIndex = appSettings.accentColorIndex
            ) {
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

                when {
                    user != null -> {
                        key(user.uid) {
                            val crewViewModel: CrewPinViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val db = FirebaseFirestore.getInstance(
                                            app.getString(R.string.firestore_database_id)
                                        )
                                        CrewPinViewModel(
                                            repository = CrewPinRepository(db),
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
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(MaterialTheme.colorScheme.background),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                signedInUiState.needsProfileSetup -> {
                                    ProfileSetupScreen(
                                        initialDisplayName = user.displayName ?: "",
                                        googlePhotoUrl = user.photoUrl?.toString(),
                                        isSaving = isSavingProfile,
                                        errorMessage = signedInUiState.errorMessage,
                                        onCheckUsername = { crewViewModel.checkUsernameAvailability(it) },
                                        onContinue = { username, displayName, gender, avatarChoice ->
                                            crewViewModel.completeProfileSetup(
                                                username = username,
                                                displayName = displayName,
                                                gender = gender,
                                                avatarChoice = avatarChoice
                                            )
                                        },
                                        onSignOut = {
                                            signOut(credManager, signOutScope)
                                        }
                                    )
                                }
                                else -> {
                                    CrewPinApp(viewModel = crewViewModel)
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
                            LaunchedEffect(pendingSpotifyCallbackUri) {
                                val uri = pendingSpotifyCallbackUri ?: return@LaunchedEffect
                                pendingSpotifyCallbackUri = null
                                guestViewModel.handleSpotifyAuthCallback(uri)
                            }
                            CrewPinApp(
                                viewModel = guestViewModel,
                                onExitGuestMode = { isGuestMode = false }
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
