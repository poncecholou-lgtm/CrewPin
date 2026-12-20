package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.AvatarChoice
import com.example.ui.components.CrewAsyncImage
import com.example.data.local.MAX_BIO_LENGTH
import com.example.data.local.MAX_DISPLAY_NAME_LENGTH
import com.example.data.local.MAX_USERNAME_LENGTH
import com.example.data.local.UserGender
import com.example.data.local.UsernameValidationResult
import com.example.data.local.daysUntilUsernameChange
import com.example.data.local.maskEmail
import com.example.data.local.normalizeUsernameInput
import com.example.data.local.validateBio
import com.example.data.local.validateDisplayName
import com.example.data.local.validateUsername
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileFullScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    spotifyConnected: Boolean,
    isSaving: Boolean,
    onConnectSpotify: () -> Unit,
    onDisconnectSpotify: () -> Unit,
    onSignOut: () -> Unit,
    onAccountDeleted: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val profile = uiState.profile
    val googlePhotoUrl = uiState.googlePhotoUrl

    val origUsername = remember(profile, uiState.settings.myUsername) {
        normalizeUsernameInput(profile?.username?.ifBlank { uiState.settings.myUsername } ?: uiState.settings.myUsername)
    }
    val origDisplayName = remember(profile, uiState.settings.myName) {
        (profile?.displayName?.ifBlank { uiState.settings.myName } ?: uiState.settings.myName).trim()
    }
    val origBio = remember(profile, uiState.settings.bio) {
        (profile?.bio?.ifBlank { uiState.settings.bio } ?: uiState.settings.bio).trim()
    }
    val origGenderKey = remember(profile, uiState.settings.myGender) {
        profile?.gender?.takeIf { it.isNotBlank() } ?: uiState.settings.myGender.takeIf { it.isNotBlank() }
    }
    val origShowGender = remember(profile, uiState.settings.myShowGender) {
        profile?.showGender ?: uiState.settings.myShowGender
    }
    val origAvatarKey = remember(profile, uiState.settings.defaultAvatarChoice, uiState.currentUserId) {
        profile?.avatarChoice?.takeIf { it.isNotBlank() }
            ?: uiState.settings.defaultAvatarChoice.takeIf { it.isNotBlank() }
            ?: resolveDefaultAvatar(uiState.currentUserId, origDisplayName).prefKey
    }

    var displayName by rememberSaveable(origDisplayName) { mutableStateOf(origDisplayName) }
    var username by rememberSaveable(origUsername) { mutableStateOf(origUsername) }
    var bio by rememberSaveable(origBio) { mutableStateOf(origBio) }
    var selectedGenderKey by rememberSaveable(origGenderKey) { mutableStateOf(origGenderKey) }
    var showGender by rememberSaveable(origShowGender) { mutableStateOf(origShowGender) }
    var avatarChoiceKey by rememberSaveable(origAvatarKey) { mutableStateOf(origAvatarKey) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }

    val selectedGender = remember(selectedGenderKey) { UserGender.fromStorageKey(selectedGenderKey) }
    val avatarChoice = remember(avatarChoiceKey) { AvatarChoice.fromKey(avatarChoiceKey) }
    val cleanUsername = normalizeUsernameInput(username)
    val daysLocked = remember(profile?.usernameChangedAtMs) {
        if (origUsername.isBlank()) 0
        else daysUntilUsernameChange(profile?.usernameChangedAtMs ?: 0L)
    }

    var usernameAvailable by remember { mutableStateOf<Boolean?>(true) }
    var checkingUsername by remember { mutableStateOf(false) }

    val usernameChanged = cleanUsername != origUsername
    val usernameValidation = remember(cleanUsername) {
        if (cleanUsername.isEmpty() && origUsername.isEmpty()) UsernameValidationResult.Valid
        else validateUsername(cleanUsername)
    }
    val displayNameError = remember(displayName) { validateDisplayName(displayName) }
    val bioError = remember(bio) { validateBio(bio) }

    LaunchedEffect(cleanUsername, origUsername) {
        if (!usernameChanged) {
            checkingUsername = false
            usernameAvailable = true
            return@LaunchedEffect
        }
        if (daysLocked > 0 || validateUsername(cleanUsername) is UsernameValidationResult.Invalid) {
            checkingUsername = false
            usernameAvailable = null
            return@LaunchedEffect
        }
        checkingUsername = true
        delay(400L)
        val res = viewModel.checkUsernameAvailability(cleanUsername, origUsername)
        checkingUsername = false
        usernameAvailable = res.getOrNull()
    }

    val isDirty = displayName.trim() != origDisplayName ||
        cleanUsername != origUsername ||
        bio.trim() != origBio ||
        selectedGenderKey != origGenderKey ||
        showGender != origShowGender ||
        avatarChoiceKey != origAvatarKey

    val isValid = displayNameError == null &&
        bioError == null &&
        (!usernameChanged || (daysLocked == 0 && usernameValidation is UsernameValidationResult.Valid && usernameAvailable == true && !checkingUsername))

    val requestBack: () -> Unit = {
        if (isDirty) showDiscardDialog = true else onBack()
    }

    Dialog(
        onDismissRequest = requestBack,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BackHandler(onBack = requestBack)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 520.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = requestBack,
                        modifier = Modifier.testTag("edit_profile_back_button")
                    ) {
                        CrewIcon(
                            name = "back",
                            contentDescription = "Back",
                            size = 24.dp,
                            tint = colors.onSurfaceVariant
                        )
                    }
                    Text(
                        text = "Edit profile",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onBackground
                    )
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp)
                ) {
                    // Avatar with green edit badge
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clickable { showAvatarSheet = true }
                                .testTag("edit_profile_avatar_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            ProfileAvatarPreview(
                                avatarChoice = avatarChoice,
                                googlePhotoUrl = googlePhotoUrl,
                                size = 86.dp
                            )
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(colors.primary)
                                    .border(2.dp, colors.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                CrewIcon(
                                    name = "edit",
                                    contentDescription = "Change avatar",
                                    size = 15.dp,
                                    tint = colors.onPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Change avatar",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showAvatarSheet = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    // Profile section
                    EditSectionHeader("PROFILE")
                    EditFieldLabel(
                        left = "Display name",
                        right = displayNameError,
                        rightIsError = displayNameError != null
                    )
                    ProfileInputBox(
                        value = displayName,
                        onValueChange = { displayName = it.take(MAX_DISPLAY_NAME_LENGTH) },
                        placeholder = "Your name",
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.testTag("edit_display_name_input")
                    )

                    val usernameRightLabel: String? = when {
                        daysLocked > 0 -> "Can change again in $daysLocked ${if (daysLocked == 1) "day" else "days"}"
                        usernameChanged && usernameValidation is UsernameValidationResult.Invalid -> usernameValidation.message
                        usernameChanged && checkingUsername -> "Checking…"
                        usernameChanged && usernameAvailable == true -> "Available"
                        usernameChanged && usernameAvailable == false -> "Already taken."
                        else -> null
                    }
                    val usernameRightIsError = usernameChanged && (
                        usernameValidation is UsernameValidationResult.Invalid || usernameAvailable == false
                        )
                    EditFieldLabel(
                        left = "Username",
                        right = usernameRightLabel,
                        rightIsError = usernameRightIsError,
                        rightIsSuccess = usernameChanged && usernameAvailable == true
                    )
                    ProfileInputBox(
                        value = username,
                        onValueChange = { raw ->
                            if (daysLocked == 0) {
                                username = raw.removePrefix("@").lowercase().filter {
                                    it.isLetterOrDigit() || it == '_'
                                }.take(MAX_USERNAME_LENGTH)
                            }
                        },
                        placeholder = "your_username",
                        leadingPrefix = "@",
                        enabled = daysLocked == 0,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next
                        ),
                        trailing = if (daysLocked > 0) {
                            {
                                CrewIcon(
                                    name = "lock",
                                    contentDescription = "Locked",
                                    size = 16.dp,
                                    tint = colors.onSurfaceVariant
                                )
                            }
                        } else null,
                        modifier = Modifier.testTag("edit_username_input")
                    )

                    EditFieldLabel(
                        left = "Bio",
                        right = "${bio.length}/$MAX_BIO_LENGTH",
                        rightIsError = bioError != null
                    )
                    ProfileInputBox(
                        value = bio,
                        onValueChange = { bio = it.take(MAX_BIO_LENGTH) },
                        placeholder = "Add a short bio…",
                        modifier = Modifier.testTag("edit_bio_input")
                    )

                    // About you section
                    EditSectionHeader("ABOUT YOU")
                    EditFieldLabel(left = "Gender", right = "Optional")
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UserGender.entries.forEach { option ->
                            val isSelected = selectedGender == option
                            ProfileSelectableChip(
                                label = option.label,
                                selected = isSelected,
                                // Changing gender NEVER overrides an already-chosen custom avatar
                                onClick = {
                                    selectedGenderKey = if (isSelected) null else option.storageKey
                                },
                                modifier = Modifier.testTag("edit_gender_${option.storageKey.lowercase()}")
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Show on my profile",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Off by default. Only your crew can see it.",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showGender,
                            onCheckedChange = { showGender = it },
                            modifier = Modifier.testTag("edit_show_gender_switch")
                        )
                    }

                    // Connected accounts section
                    EditSectionHeader("CONNECTED")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "G",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Google",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = maskEmail(uiState.currentUserEmail).ifBlank { "Signed in" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Text(
                            text = if (uiState.isGuestMode) "Preview" else "Signed in",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = if (spotifyConnected) onDisconnectSpotify else onConnectSpotify)
                            .padding(vertical = 12.dp)
                            .testTag("edit_spotify_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrewIcon(
                            name = "listening",
                            contentDescription = "Spotify",
                            size = 20.dp,
                            tint = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Spotify",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (spotifyConnected) "Disconnect" else "Connect",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (spotifyConnected) colors.error else colors.primary
                        )
                    }

                    // Account section
                    EditSectionHeader("ACCOUNT")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onSignOut)
                            .padding(vertical = 14.dp)
                            .testTag("edit_sign_out_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrewIcon(
                            name = "leave",
                            contentDescription = "Sign out",
                            size = 20.dp,
                            tint = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Sign out",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurface
                        )
                    }
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable {
                                deleteConfirmText = ""
                                showDeleteDialog = true
                            }
                            .padding(vertical = 14.dp)
                            .testTag("edit_delete_account_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CrewIcon(
                            name = "delete",
                            contentDescription = "Delete account",
                            size = 20.dp,
                            tint = colors.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Delete account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.error
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }

                // Pinned save bar
                HorizontalDivider(color = colors.outlineVariant)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            viewModel.saveProfileChanges(
                                username = cleanUsername,
                                displayName = displayName.trim(),
                                bio = bio.trim(),
                                gender = selectedGender,
                                showGender = showGender,
                                avatarChoice = avatarChoice,
                                onSaved = onBack
                            )
                        },
                        enabled = isDirty && isValid && !isSaving,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("edit_save_changes_button")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.onPrimary
                            )
                        } else {
                            Text(
                                text = "Save changes",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAvatarSheet) {
        val hasGooglePhoto = !googlePhotoUrl.isNullOrBlank()
        AlertDialog(
            onDismissRequest = { showAvatarSheet = false },
            title = { Text("Choose avatar") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                ) {
                    AvatarChoiceOption(
                        label = "Blue",
                        selected = avatarChoice == AvatarChoice.BLUE,
                        onClick = {
                            avatarChoiceKey = AvatarChoice.BLUE.key
                            showAvatarSheet = false
                        }
                    ) {
                        Image(
                            painter = painterResource(id = DefaultAvatar.BLUE.roundRes),
                            contentDescription = "Blue avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                        )
                    }
                    AvatarChoiceOption(
                        label = "Purple",
                        selected = avatarChoice == AvatarChoice.PURPLE,
                        onClick = {
                            avatarChoiceKey = AvatarChoice.PURPLE.key
                            showAvatarSheet = false
                        }
                    ) {
                        Image(
                            painter = painterResource(id = DefaultAvatar.PURPLE.roundRes),
                            contentDescription = "Purple avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(CircleShape)
                        )
                    }
                    AvatarChoiceOption(
                        label = "My photo",
                        selected = avatarChoice == AvatarChoice.GOOGLE,
                        enabled = hasGooglePhoto,
                        onClick = {
                            if (hasGooglePhoto) {
                                avatarChoiceKey = AvatarChoice.GOOGLE.key
                                showAvatarSheet = false
                            }
                        }
                    ) {
                        if (hasGooglePhoto) {
                            CrewAsyncImage(
                                model = googlePhotoUrl,
                                contentDescription = "Google photo",
                                contentScale = ContentScale.Crop,
                                aspectRatio = 1f,
                                shape = CircleShape,
                                showRetryText = false,
                                compactFallback = true,
                                modifier = Modifier.size(52.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainerHighest),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("G", fontWeight = FontWeight.SemiBold, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarSheet = false }) {
                    Text("Done")
                }
            }
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard changes?") },
            text = { Text("You have unsaved changes to your profile. Discard them and leave?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Keep editing")
                }
            }
        )
    }

    if (showDeleteDialog) {
        val requiredToken = if (origUsername.isNotBlank()) "@$origUsername" else origDisplayName
        val matches = deleteConfirmText.trim().equals(requiredToken, ignoreCase = true) ||
            (origUsername.isNotBlank() && deleteConfirmText.trim().equals(origUsername, ignoreCase = true))
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This deletes your profile, releases your username, and removes your notes and live location sharing. Type $requiredToken to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        singleLine = true,
                        placeholder = { Text(requiredToken) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteAccount(
                            context = context,
                            onDeleted = onAccountDeleted
                        )
                    },
                    enabled = matches,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.error,
                        contentColor = colors.onError
                    ),
                    modifier = Modifier.testTag("delete_account_confirm_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun EditSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp, bottom = 6.dp)
    )
}

@Composable
private fun EditFieldLabel(
    left: String,
    right: String? = null,
    rightIsError: Boolean = false,
    rightIsSuccess: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = left,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurfaceVariant
        )
        if (!right.isNullOrBlank()) {
            Text(
                text = right,
                style = MaterialTheme.typography.labelSmall,
                color = when {
                    rightIsError -> colors.error
                    rightIsSuccess -> colors.primary
                    else -> colors.onSurfaceVariant
                }
            )
        }
    }
}
