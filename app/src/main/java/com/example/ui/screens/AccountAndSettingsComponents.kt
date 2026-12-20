package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AppBackgroundStyle
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.CrewSettings
import com.example.ui.CrewPinUiState
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral
import kotlin.math.roundToInt

private val STATUS_PRESETS = listOf(
    "Down to hang!",
    "Listening to music 🎧",
    "At a café ☕",
    "On the road 🚗",
    "Movie night 🍿",
    "Studying 📚"
)

private val SETTINGS_REGIONS = listOf(
    "us" to "US / Global",
    "ph" to "Philippines",
    "gb" to "UK",
    "kr" to "Korea",
    "jp" to "Japan"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountProfileCard(
    uiState: CrewPinUiState,
    onEditAccount: () -> Unit,
    onEditMusicProfile: () -> Unit,
    onChangeStatus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = uiState.settings
    val statusAccent = statusAccentColor(s.presenceStatus)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("account_profile_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(ElectricSky.copy(alpha = 0.5f), LavenderPop.copy(alpha = 0.5f)))
        ),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clickable(onClick = onEditAccount),
                    contentAlignment = Alignment.Center
                ) {
                    EmojiAvatar(
                        emoji = s.myEmoji,
                        colorIndex = 2,
                        size = 62.dp,
                        photoUri = s.profilePhotoUri,
                        userId = uiState.currentUserId,
                        displayName = s.myName,
                        defaultAvatarChoice = s.defaultAvatarChoice,
                        isSquareProfile = true
                    )
                    Surface(
                        shape = CircleShape,
                        color = SunsetCoral,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Change profile photo",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = s.myName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        TagPill("${s.presenceStatus.emoji} ${s.presenceStatus.label}", statusAccent)
                    }
                    Text(
                        text = s.noteBubble.ifBlank { s.statusLine },
                        style = MaterialTheme.typography.bodySmall,
                        color = statusAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = uiState.currentUserEmail ?: if (uiState.isGuestMode) "Guest Preview Account" else "Signed in with Google",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (s.bio.isNotBlank()) {
                        Text(
                            text = s.bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onEditAccount,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("edit_account_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit Account & Photo")
                }

                OutlinedButton(
                    onClick = onChangeStatus,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("crew_change_status_button")
                ) {
                    Text("Set Active Status")
                }

                OutlinedButton(
                    onClick = onEditMusicProfile,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("edit_music_links_button")
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Spotify & YouTube")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppSettingsCard(
    settings: CrewSettings,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectBackgroundStyle: (AppBackgroundStyle) -> Unit = {},
    onChangeUiScale: (Float) -> Unit = {},
    onChangeFontScale: (Float) -> Unit = {},
    onSelectChatBgPreset: (Int) -> Unit = {},
    onSelectHitsRegion: (String) -> Unit,
    onToggleBeginnerGuide: (Boolean) -> Unit,
    onToggleCompactCards: (Boolean) -> Unit,
    onClearMusicCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chatBgPresets = remember {
        listOf(
            0 to "Default",
            1 to "Sage",
            2 to "Slate",
            3 to "Sand",
            4 to "Clay",
            5 to "Rose"
        )
    }
    val chatBgSwatches = remember {
        listOf(
            Color.Transparent,
            Color(0xFF1F332B),
            Color(0xFF1D2939),
            Color(0xFF332D22),
            Color(0xFF362421),
            Color(0xFF35212B)
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_settings_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text("Display & UI Settings", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Change background color, make UI smaller or bigger, and tune layout",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Theme Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val icon = when (mode) {
                            AppThemeMode.SYSTEM -> Icons.Default.SettingsBrightness
                            AppThemeMode.DARK -> Icons.Default.DarkMode
                            AppThemeMode.LIGHT -> Icons.Default.LightMode
                        }
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSelectThemeMode(mode) },
                            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Background Color Swatches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Background Color", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = settings.backgroundStyle.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppBackgroundStyle.entries.forEach { style ->
                        val selected = settings.backgroundStyle == style
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectBackgroundStyle(style) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("bg_style_${style.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(style.swatchHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.Transparent)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color(style.swatchHex),
                                    border = BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Color(style.accentHex) else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected ${style.label}",
                                                tint = Color(style.accentHex),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(style.accentHex))
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // UI Scale (Smaller / Bigger)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.FormatSize, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("UI Size", style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        text = "${(settings.uiScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.88f to "Smaller", 1.0f to "Normal", 1.10f to "Bigger", 1.20f to "XL").forEach { (preset, label) ->
                        val active = kotlin.math.abs(settings.uiScale - preset) < 0.03f
                        FilterChip(
                            selected = active,
                            onClick = { onChangeUiScale(preset) },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("ui_scale_${label.lowercase()}")
                        )
                    }
                }
                Slider(
                    value = settings.uiScale.coerceIn(0.85f, 1.25f),
                    onValueChange = { onChangeUiScale(it) },
                    valueRange = 0.85f..1.25f,
                    modifier = Modifier.testTag("ui_scale_slider")
                )
            }

            // Text Size
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Text Size", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${(settings.fontScale * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = settings.fontScale.coerceIn(0.85f, 1.30f),
                    onValueChange = { onChangeFontScale(it) },
                    valueRange = 0.85f..1.30f,
                    modifier = Modifier.testTag("font_scale_slider")
                )
            }

            // Chat Wallpaper Tint
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Wallpaper, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("Chat Background Tint", style = MaterialTheme.typography.labelLarge)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    chatBgPresets.forEach { (idx, label) ->
                        val active = settings.chatBgPreset == idx
                        FilterChip(
                            selected = active,
                            onClick = { onSelectChatBgPreset(idx) },
                            leadingIcon = {
                                val swatch = chatBgSwatches.getOrElse(idx) { Color.Transparent }
                                Surface(
                                    shape = CircleShape,
                                    color = if (swatch == Color.Transparent) MaterialTheme.colorScheme.surfaceContainerHigh else swatch,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.size(14.dp)
                                ) {}
                            },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("chat_bg_preset_$idx")
                        )
                    }
                }
            }

            // Default Song Hits Region
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Default Song Hits Chart Region", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SETTINGS_REGIONS.forEach { (code, label) ->
                        FilterChip(
                            selected = settings.preferredHitsRegion == code,
                            onClick = { onSelectHitsRegion(code) },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }

            HorizontalDivider()

            // Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Beginner Quick Tips", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Show helpful step-by-step guide cards across tabs",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.showBeginnerGuide,
                    onCheckedChange = onToggleBeginnerGuide
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Compact Mode", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Tighter spacing for dense lists and rosters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = settings.compactCards,
                    onCheckedChange = onToggleCompactCards
                )
            }

            OutlinedButton(
                onClick = onClearMusicCache,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh Cached Song Artwork & Previews")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrewSnapshotAndToolsCard(
    uiState: CrewPinUiState,
    onExportRecap: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("crew_snapshot_card"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, GoldenAmber.copy(alpha = 0.4f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldenAmber)
                Text("Crew Snapshot & Recap", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TagPill("📸 ${uiState.memories.size} Memories", SunsetCoral)
                TagPill("💬 ${uiState.quotes.size} Quotes", LavenderPop)
                TagPill("🎵 ${uiState.jamTracks.size} Songs", GoldenAmber)
                TagPill("🎬 ${uiState.movies.size} Movies", ElectricSky)
                TagPill("📍 ${uiState.spots.size} Spots", MintPulse)
            }

            Button(
                onClick = onExportRecap,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("export_crew_recap_button")
            ) {
                Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Full Crew Recap")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditAccountAndProfileDialog(
    settings: CrewSettings,
    canEditCrew: Boolean,
    userId: String = "",
    onDismiss: () -> Unit,
    onSave: (
        crewName: String,
        myName: String,
        myEmoji: String,
        currency: String,
        bio: String,
        statusLine: String,
        pickedPhotoUri: String?,
        clearPhoto: Boolean
    ) -> Unit,
    onSaveDefaultAvatarChoice: ((String) -> Unit)? = null
) {
    var cName by remember(settings.crewName) { mutableStateOf(settings.crewName) }
    var mName by remember(settings.myName) { mutableStateOf(settings.myName) }
    var mEmoji by remember(settings.myEmoji) { mutableStateOf(settings.myEmoji) }
    var cur by remember(settings.currencySymbol) { mutableStateOf(settings.currencySymbol) }
    var bio by remember(settings.bio) { mutableStateOf(settings.bio) }
    var statusLine by remember(settings.statusLine) { mutableStateOf(settings.statusLine) }
    var pickedPhotoUri by remember(settings.profilePhotoUri) {
        mutableStateOf(settings.profilePhotoUri.takeIf { it.isNotBlank() })
    }
    var defaultAvatarChoice by remember(settings.defaultAvatarChoice) {
        mutableStateOf(settings.defaultAvatarChoice)
    }
    var clearPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedPhotoUri = uri.toString()
            clearPhoto = false
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Account & Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Profile Picture Preview & Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    EmojiAvatar(
                        emoji = mEmoji,
                        colorIndex = 2,
                        size = 64.dp,
                        photoUri = if (clearPhoto) null else pickedPhotoUri,
                        userId = userId,
                        displayName = mName,
                        defaultAvatarChoice = defaultAvatarChoice,
                        isSquareProfile = true
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.testTag("pick_profile_photo_button")
                        ) {
                            CrewIcon(name = "camera", contentDescription = null, size = 18.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (!pickedPhotoUri.isNullOrBlank() && !clearPhoto) "Change Photo" else "Add Profile Photo")
                        }
                        if (!pickedPhotoUri.isNullOrBlank() && !clearPhoto) {
                            TextButton(
                                onClick = {
                                    clearPhoto = true
                                    pickedPhotoUri = null
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                CrewIcon(name = "delete", contentDescription = null, size = 16.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Use Default Avatar")
                            }
                        }
                    }
                }

                // Default Avatar Picker (Auto from user ID hash, Blue, or Purple)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val autoResolved = resolveDefaultAvatar(userId = userId, fallbackName = mName, preferred = "")
                    Text("Default Avatar", style = MaterialTheme.typography.labelLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple("", "Auto (${autoResolved.label})", autoResolved.squareRes),
                            Triple(DefaultAvatar.BLUE.prefKey, DefaultAvatar.BLUE.label, DefaultAvatar.BLUE.squareRes),
                            Triple(DefaultAvatar.PURPLE.prefKey, DefaultAvatar.PURPLE.label, DefaultAvatar.PURPLE.squareRes)
                        ).forEach { (key, label, resId) ->
                            val selected = defaultAvatarChoice == key
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        defaultAvatarChoice = key
                                        onSaveDefaultAvatarChoice?.invoke(key)
                                    }
                                    .testTag("default_avatar_option_${key.ifBlank { "auto" }}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = resId),
                                        contentDescription = "$label default avatar",
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                    )
                                    Text(
                                        text = if (key.isEmpty()) "Auto" else label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = mName,
                    onValueChange = { mName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = statusLine,
                    onValueChange = { statusLine = it },
                    label = { Text("Status Vibe") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STATUS_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = statusLine == preset,
                            onClick = { statusLine = preset },
                            label = { Text(preset, maxLines = 1) }
                        )
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(160) },
                    label = { Text("Short Bio (Optional)") },
                    placeholder = { Text("e.g., Always down for late-night ramen & OPM") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Avatar Emoji (Fallback)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("😎", "😄", "🥳", "🫶", "🎧", "🔥", "🌙", "☕").forEach { e ->
                        FilterChip(selected = mEmoji == e, onClick = { mEmoji = e }, label = { Text(e) })
                    }
                }

                if (canEditCrew) {
                    HorizontalDivider()
                    OutlinedTextField(
                        value = cName,
                        onValueChange = { cName = it },
                        label = { Text("Crew Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Currency for Splits", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("₱", "$", "€", "£", "¥").forEach { sym ->
                            FilterChip(selected = cur == sym, onClick = { cur = sym }, label = { Text(sym) })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(cName, mName, mEmoji, cur, bio, statusLine, pickedPhotoUri, clearPhoto)
                },
                enabled = mName.isNotBlank()
            ) {
                Text("Save Account")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
