package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AvatarChoice
import com.example.ui.components.CrewAsyncImage
import com.example.data.local.MAX_DISPLAY_NAME_LENGTH
import com.example.data.local.MAX_USERNAME_LENGTH
import com.example.data.local.UserGender
import com.example.data.local.UsernameValidationResult
import com.example.data.local.normalizeUsernameInput
import com.example.data.local.suggestAvatarForGender
import com.example.data.local.validateDisplayName
import com.example.data.local.validateUsername
import com.example.ui.theme.LocalThemeTransition
import com.example.ui.theme.ThemePreviewCardPair
import kotlinx.coroutines.delay

private sealed class HandleCheckState {
    data object Idle : HandleCheckState()
    data object Checking : HandleCheckState()
    data object Available : HandleCheckState()
    data object Taken : HandleCheckState()
    data class Error(val message: String) : HandleCheckState()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupScreen(
    initialDisplayName: String,
    googlePhotoUrl: String?,
    isSaving: Boolean,
    errorMessage: String?,
    isSunnySelected: Boolean = true,
    initialInviteCode: String? = null,
    onCheckUsername: suspend (String) -> Result<Boolean>,
    onContinue: (
        username: String,
        displayName: String,
        gender: UserGender?,
        avatarChoice: AvatarChoice,
        initialCrewName: String,
        joinInviteCode: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    // Prevent backing past the mandatory first-login setup gate
    BackHandler { }

    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable {
        mutableStateOf(initialDisplayName.trim().take(MAX_DISPLAY_NAME_LENGTH))
    }
    var selectedGenderKey by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedGender = remember(selectedGenderKey) { UserGender.fromStorageKey(selectedGenderKey) }

    var userManuallyPickedAvatar by rememberSaveable { mutableStateOf(false) }
    var avatarChoiceKey by rememberSaveable { mutableStateOf(AvatarChoice.BLUE.key) }
    val avatarChoice = remember(avatarChoiceKey) { AvatarChoice.fromKey(avatarChoiceKey) }

    var crewSetupMode by rememberSaveable {
        mutableStateOf(if (!initialInviteCode.isNullOrBlank()) "join" else "create")
    }
    var firstCrewName by rememberSaveable { mutableStateOf("") }
    var inviteCodeInput by rememberSaveable { mutableStateOf(initialInviteCode.orEmpty()) }
    LaunchedEffect(initialInviteCode) {
        if (!initialInviteCode.isNullOrBlank() && inviteCodeInput.isBlank()) {
            crewSetupMode = "join"
            inviteCodeInput = initialInviteCode
        }
    }

    var checkState by remember { mutableStateOf<HandleCheckState>(HandleCheckState.Idle) }

    val cleanUsername = normalizeUsernameInput(username)
    val usernameValidation = remember(cleanUsername) { validateUsername(cleanUsername) }
    val displayNameError = remember(displayName) { validateDisplayName(displayName) }

    LaunchedEffect(cleanUsername) {
        if (cleanUsername.isEmpty()) {
            checkState = HandleCheckState.Idle
            return@LaunchedEffect
        }
        val validation = validateUsername(cleanUsername)
        if (validation is UsernameValidationResult.Invalid) {
            checkState = HandleCheckState.Idle
            return@LaunchedEffect
        }
        checkState = HandleCheckState.Checking
        delay(400L)
        val result = onCheckUsername(cleanUsername)
        checkState = result.fold(
            onSuccess = { available -> if (available) HandleCheckState.Available else HandleCheckState.Taken },
            onFailure = { HandleCheckState.Error(it.message ?: "Couldn't check availability") }
        )
    }

    val canContinue = !isSaving &&
        usernameValidation is UsernameValidationResult.Valid &&
        checkState == HandleCheckState.Available &&
        displayNameError == null

    val hasGooglePhoto = !googlePhotoUrl.isNullOrBlank()
    val colors = MaterialTheme.colorScheme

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
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Set up your profile",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Signed in with Google",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))
            ProfileAvatarPreview(
                avatarChoice = avatarChoice,
                googlePhotoUrl = googlePhotoUrl,
                size = 84.dp
            )

            Spacer(modifier = Modifier.height(18.dp))
            // Username label + live availability status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Username",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                when {
                    cleanUsername.isNotEmpty() && usernameValidation is UsernameValidationResult.Invalid -> {
                        Text(
                            text = usernameValidation.message,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.error
                        )
                    }
                    checkState == HandleCheckState.Checking -> {
                        Text(
                            text = "Checking…",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    checkState == HandleCheckState.Available -> {
                        Text(
                            text = "Available",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = colors.primary,
                            modifier = Modifier.testTag("username_available_label")
                        )
                    }
                    checkState == HandleCheckState.Taken -> {
                        Text(
                            text = "Already taken.",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = colors.error,
                            modifier = Modifier.testTag("username_taken_label")
                        )
                    }
                    checkState is HandleCheckState.Error -> {
                        Text(
                            text = (checkState as HandleCheckState.Error).message,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.error
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            ProfileInputBox(
                value = username,
                onValueChange = { raw ->
                    username = raw.removePrefix("@").lowercase().filter {
                        it.isLetterOrDigit() || it == '_'
                    }.take(MAX_USERNAME_LENGTH)
                },
                placeholder = "your_username",
                leadingPrefix = "@",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.None,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Next
                ),
                trailing = {
                    when (checkState) {
                        HandleCheckState.Checking -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.onSurfaceVariant
                            )
                        }
                        HandleCheckState.Available -> {
                            CrewIcon(
                                name = "success",
                                contentDescription = "Available",
                                size = 18.dp,
                                tint = colors.primary
                            )
                        }
                        HandleCheckState.Taken -> {
                            CrewIcon(
                                name = "warning",
                                contentDescription = "Already taken",
                                size = 18.dp,
                                tint = colors.error
                            )
                        }
                        else -> Unit
                    }
                },
                modifier = Modifier.testTag("setup_username_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Display name",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                if (displayNameError != null && displayName.isNotEmpty()) {
                    Text(
                        text = displayNameError,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            ProfileInputBox(
                value = displayName,
                onValueChange = { displayName = it.take(MAX_DISPLAY_NAME_LENGTH) },
                placeholder = "Your name",
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.testTag("setup_display_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Gender",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "Optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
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
                        onClick = {
                            selectedGenderKey = if (isSelected) null else option.storageKey
                            // Suggest default avatar only while the user hasn't manually picked one
                            if (!userManuallyPickedAvatar) {
                                avatarChoiceKey = suggestAvatarForGender(if (isSelected) null else option).key
                            }
                        },
                        modifier = Modifier.testTag("setup_gender_${option.storageKey.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Avatar",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarChoiceOption(
                    label = "Blue",
                    selected = avatarChoice == AvatarChoice.BLUE,
                    onClick = {
                        userManuallyPickedAvatar = true
                        avatarChoiceKey = AvatarChoice.BLUE.key
                    },
                    modifier = Modifier.testTag("setup_avatar_blue")
                ) {
                    Image(
                        painter = painterResource(id = DefaultAvatar.BLUE.roundRes),
                        contentDescription = "Blue avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                    )
                }
                AvatarChoiceOption(
                    label = "Purple",
                    selected = avatarChoice == AvatarChoice.PURPLE,
                    onClick = {
                        userManuallyPickedAvatar = true
                        avatarChoiceKey = AvatarChoice.PURPLE.key
                    },
                    modifier = Modifier.testTag("setup_avatar_purple")
                ) {
                    Image(
                        painter = painterResource(id = DefaultAvatar.PURPLE.roundRes),
                        contentDescription = "Purple avatar",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                    )
                }
                AvatarChoiceOption(
                    label = "My photo",
                    selected = avatarChoice == AvatarChoice.GOOGLE,
                    enabled = hasGooglePhoto,
                    onClick = {
                        if (hasGooglePhoto) {
                            userManuallyPickedAvatar = true
                            avatarChoiceKey = AvatarChoice.GOOGLE.key
                        }
                    },
                    modifier = Modifier.testTag("setup_avatar_google")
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
                            Text(
                                text = "G",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Pick your look",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            val transitionController = LocalThemeTransition.current
            ThemePreviewCardPair(
                isSunnySelected = isSunnySelected,
                onSelectTheme = { targetIsSunny, origin ->
                    transitionController.requestThemeChange(targetIsSunny, origin)
                }
            )

            Spacer(modifier = Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceContainerHigh.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_crew_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (!initialInviteCode.isNullOrBlank()) "Invite link ready" else "Your first crew",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface
                        )
                        Text(
                            text = "Optional",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileSelectableChip(
                            label = "Start crew",
                            selected = crewSetupMode == "create",
                            onClick = { crewSetupMode = "create" },
                            modifier = Modifier.testTag("setup_crew_mode_create")
                        )
                        ProfileSelectableChip(
                            label = "Join with invite",
                            selected = crewSetupMode == "join",
                            onClick = { crewSetupMode = "join" },
                            modifier = Modifier.testTag("setup_crew_mode_join")
                        )
                    }
                    if (crewSetupMode == "create") {
                        ProfileInputBox(
                            value = firstCrewName,
                            onValueChange = { firstCrewName = it.take(40) },
                            placeholder = "e.g. Night Owls, Barkada (or skip)",
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.testTag("setup_crew_name_input")
                        )
                    } else {
                        ProfileInputBox(
                            value = inviteCodeInput,
                            onValueChange = { inviteCodeInput = it.take(160) },
                            placeholder = "CREW-XXXXXX or paste invite link",
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                autoCorrectEnabled = false,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.testTag("setup_invite_code_input")
                        )
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = {
                    val chosenCrewName = if (crewSetupMode == "create") firstCrewName.trim() else ""
                    val chosenInviteCode = if (crewSetupMode == "join") inviteCodeInput.trim() else ""
                    onContinue(
                        cleanUsername,
                        displayName.trim(),
                        selectedGender,
                        avatarChoice,
                        chosenCrewName,
                        chosenInviteCode
                    )
                },
                enabled = canContinue,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("setup_continue_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.onPrimary
                    )
                } else {
                    Text(
                        text = "Continue",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "You can change all of this later in Settings. Gender is only used to suggest your default avatar.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Sign out instead",
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onSignOut)
                    .minimumInteractiveComponentSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("setup_sign_out_link")
            )
        }
    }
}

@Composable
internal fun ProfileAvatarPreview(
    avatarChoice: AvatarChoice,
    googlePhotoUrl: String?,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceContainerHighest)
            .border(1.dp, colors.outlineVariant, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        when {
            avatarChoice == AvatarChoice.GOOGLE && !googlePhotoUrl.isNullOrBlank() -> {
                CrewAsyncImage(
                    model = googlePhotoUrl,
                    contentDescription = "Google profile photo",
                    contentScale = ContentScale.Crop,
                    aspectRatio = 1f,
                    shape = CircleShape,
                    showRetryText = false,
                    compactFallback = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            avatarChoice == AvatarChoice.PURPLE -> {
                Image(
                    painter = painterResource(id = DefaultAvatar.PURPLE.squareRes),
                    contentDescription = "Purple avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Image(
                    painter = painterResource(id = DefaultAvatar.BLUE.squareRes),
                    contentDescription = "Blue avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
internal fun ProfileInputBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingPrefix: String? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceContainerHigh.copy(alpha = if (enabled) 1f else 0.55f))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!leadingPrefix.isNullOrEmpty()) {
            Text(
                text = leadingPrefix,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = singleLine,
                keyboardOptions = keyboardOptions,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = if (enabled) colors.onSurface else colors.onSurfaceVariant
                ),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
internal fun ProfileSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainerHigh,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) colors.primary else Color.Transparent
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
internal fun AvatarChoiceOption(
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    color = if (selected) colors.primary else Color.Transparent,
                    shape = CircleShape
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = when {
                !enabled -> colors.onSurfaceVariant.copy(alpha = 0.45f)
                selected -> colors.primary
                else -> colors.onSurfaceVariant
            }
        )
    }
}
