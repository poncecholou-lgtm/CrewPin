package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.SpotCategory
import com.example.data.local.SpotEntity
import com.example.data.prefs.CrewPetKind
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SunsetCoral
import kotlin.math.roundToInt

private data class MapPinNode(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accent: Color,
    val mapX: Float,
    val mapY: Float,
    val lat: Double?,
    val lng: Double?,
    val badge: String,
    val isPulsing: Boolean = false,
    val isMemberPin: Boolean = false,
    val memberUserId: String = "",
    val memberName: String = "",
    val memberAvatarChoice: String = "",
    val memberPhotoUrl: String? = null
)

@Composable
fun MapScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onJumpToVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasLocPerm by remember { mutableStateOf(CrewShareHelper.hasLocationPermission(context)) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    var showLiveDialog by remember { mutableStateOf(false) }
    var showComeThroughDialog by remember { mutableStateOf(false) }
    var showSpotDialog by remember { mutableStateOf(false) }
    var selectedPin by remember { mutableStateOf<MapPinNode?>(null) }

    val locLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocPerm = granted
        when (pendingAction) {
            "live" -> showLiveDialog = true
            "come" -> showComeThroughDialog = true
            "spot" -> showSpotDialog = true
        }
        pendingAction = null
    }

    val openWithLocation: (String, () -> Unit) -> Unit = { tag, fallback ->
        if (hasLocPerm) {
            fallback()
        } else {
            pendingAction = tag
            locLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val focusedMapMemberUid by viewModel.focusedMapMemberUid.collectAsStateWithLifecycle()

    val pinNodes = remember(
        uiState.activeLiveOut,
        uiState.activeComeThroughs,
        uiState.memories,
        uiState.spots,
        uiState.publicProfiles,
        uiState.settings.defaultAvatarChoice,
        uiState.settings.profilePhotoUri
    ) {
        buildList {
            uiState.activeLiveOut?.let { live ->
                add(
                    MapPinNode(
                        id = "live_${live.id}",
                        title = "${live.friendName} (You)",
                        subtitle = live.statusText,
                        emoji = live.emoji,
                        accent = MintPulse,
                        mapX = live.mapX.toFloat(),
                        mapY = live.mapY.toFloat(),
                        lat = live.latitude,
                        lng = live.longitude,
                        badge = live.expiresAtMs?.let { formatRemaining(it) } ?: "LIVE",
                        isPulsing = true,
                        isMemberPin = true,
                        memberUserId = live.userId.ifBlank { uiState.currentUserId },
                        memberName = live.friendName,
                        memberAvatarChoice = uiState.resolveMemberAvatarChoice(live.userId, live.friendName),
                        memberPhotoUrl = uiState.resolveMemberPhotoUrl(live.userId, live.friendName)
                    )
                )
            }
            uiState.activeComeThroughs.forEach { ct ->
                add(
                    MapPinNode(
                        id = "ct_${ct.id}",
                        title = "Come Through • ${ct.friendName}",
                        subtitle = ct.statusText,
                        emoji = ct.emoji.ifBlank { "📣" },
                        accent = ElectricSky,
                        mapX = ct.mapX.toFloat(),
                        mapY = ct.mapY.toFloat(),
                        lat = ct.latitude,
                        lng = ct.longitude,
                        badge = ct.expiresAtMs?.let { formatRemaining(it) } ?: "NOW",
                        isPulsing = true,
                        isMemberPin = true,
                        memberUserId = ct.userId,
                        memberName = ct.friendName,
                        memberAvatarChoice = uiState.resolveMemberAvatarChoice(ct.userId, ct.friendName),
                        memberPhotoUrl = uiState.resolveMemberPhotoUrl(ct.userId, ct.friendName)
                    )
                )
            }
            uiState.memories.take(12).forEach { mem ->
                add(
                    MapPinNode(
                        id = "mem_${mem.id}",
                        title = mem.title,
                        subtitle = mem.locationLabel.ifBlank { mem.story.take(40) },
                        emoji = "📸",
                        accent = SunsetCoral,
                        mapX = mem.mapX.toFloat(),
                        mapY = mem.mapY.toFloat(),
                        lat = mem.latitude,
                        lng = mem.longitude,
                        badge = mem.tag
                    )
                )
            }
            uiState.spots.forEach { spot ->
                add(
                    MapPinNode(
                        id = "spot_${spot.id}",
                        title = spot.name,
                        subtitle = spot.note.ifBlank { spot.spotCategory.label },
                        emoji = spot.spotCategory.emoji,
                        accent = if (spot.spotCategory == SpotCategory.AVOID) SoftRose else GoldenAmber,
                        mapX = spot.mapX.toFloat(),
                        mapY = spot.mapY.toFloat(),
                        lat = spot.latitude,
                        lng = spot.longitude,
                        badge = "${spot.ratingInt}★"
                    )
                )
            }
        }
    }

    LaunchedEffect(focusedMapMemberUid, pinNodes) {
        val targetUid = focusedMapMemberUid ?: return@LaunchedEffect
        val match = pinNodes.firstOrNull {
            it.isMemberPin && it.memberUserId.isNotBlank() && it.memberUserId == targetUid
        }
        if (match != null) {
            selectedPin = match
        }
        viewModel.consumeFocusedMapMember()
    }

    val isOnline by com.example.data.network.NetworkConnectivityObserver.observeIsOnline(context)
        .collectAsStateWithLifecycle(initialValue = true)
    var mapFilter by remember { mutableStateOf("all") }
    val filteredPins = remember(pinNodes, mapFilter) {
        when (mapFilter) {
            "live" -> pinNodes.filter { it.id.startsWith("live_") || it.id.startsWith("ct_") }
            "memories" -> pinNodes.filter { it.id.startsWith("mem_") }
            "spots" -> pinNodes.filter { it.id.startsWith("spot_") }
            else -> pinNodes
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Hero Interactive Map with overlaid status, filter chips, and live Stop sharing banner
            item {
                val activeLive = uiState.activeLiveOut
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(308.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    InteractiveCrewMap(
                        pins = filteredPins,
                        selectedPinId = selectedPin?.id,
                        onSelectPin = { selectedPin = it },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top overlay: Synced green-dot pill
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("live" to "Live", "memories" to "Memories", "spots" to "Spots").forEach { (key, label) ->
                                val selected = mapFilter == key
                                Surface(
                                    onClick = { mapFilter = if (selected) "all" else key },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                )
                                Text(
                                    text = if (isOnline) "Synced" else "Offline",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Safety banner with countdown + red Stop button while sharing live
                    if (activeLive != null) {
                        val remainingLabel = activeLive.expiresAtMs?.let { formatRemaining(it) } ?: "Live"
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 26.dp)
                                .testTag("live_sharing_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sharing live · $remainingLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { viewModel.stopLiveOut() },
                                    modifier = Modifier.testTag("map_stop_live_button")
                                ) {
                                    Text(
                                        text = "Stop",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Rounded overlapping action sheet below map hero
            item {
                val activeLive = uiState.activeLiveOut
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-16).dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.outline)
                        )

                        AnimatedVisibility(visible = selectedPin != null) {
                            selectedPin?.let { pin ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (pin.isMemberPin) {
                                                    Modifier.clickable {
                                                        viewModel.openMemberProfile(
                                                            com.example.data.local.MemberProfileTarget(
                                                                userId = pin.memberUserId,
                                                                fallbackName = pin.memberName,
                                                                fallbackEmoji = pin.emoji,
                                                                fallbackAvatarChoice = pin.memberAvatarChoice,
                                                                fallbackPhotoUrl = pin.memberPhotoUrl,
                                                                originScreen = "map"
                                                            )
                                                        )
                                                    }
                                                } else Modifier
                                            )
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (pin.isMemberPin) {
                                            EmojiAvatar(
                                                emoji = pin.emoji,
                                                colorIndex = (pin.memberName.hashCode() and 0x7fffffff) % 6,
                                                size = 38.dp,
                                                photoUri = pin.memberPhotoUrl,
                                                userId = pin.memberUserId,
                                                displayName = pin.memberName,
                                                defaultAvatarChoice = pin.memberAvatarChoice
                                            )
                                        } else {
                                            Text(pin.emoji, fontSize = 22.sp)
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pin.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (pin.isMemberPin) "${pin.subtitle} • Tap for profile" else pin.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { CrewShareHelper.openInMaps(context, pin.lat, pin.lng, pin.title) }
                                        ) {
                                            Icon(Icons.Default.Navigation, contentDescription = "Open in Maps")
                                        }
                                        IconButton(
                                            onClick = {
                                                val link = CrewShareHelper.mapsShareLink(pin.lat, pin.lng, pin.title)
                                                CrewShareHelper.shareText(
                                                    context,
                                                    pin.title,
                                                    "${pin.emoji} ${pin.title}\n${pin.subtitle}\n$link"
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = "Share pin")
                                        }
                                    }
                                }
                            }
                        }

                        // Primary green "I'm out" + neutral secondary "Home safe"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (activeLive == null) {
                                Button(
                                    onClick = { openWithLocation("live") { showLiveDialog = true } },
                                    shape = RoundedCornerShape(22.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("map_im_out_button")
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("I'm out", maxLines = 1, fontWeight = FontWeight.SemiBold)
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        val link = CrewShareHelper.mapsShareLink(
                                            activeLive.latitude,
                                            activeLive.longitude,
                                            activeLive.statusText
                                        )
                                        CrewShareHelper.shareText(
                                            context,
                                            "Share my location",
                                            "${uiState.settings.myEmoji} ${uiState.settings.myName} is out: ${activeLive.statusText}\n$link"
                                        )
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share link", maxLines = 1)
                                }
                            }

                            val mapTokens = CrewTheme.tokens
                            FilledTonalButton(
                                onClick = {
                                    viewModel.checkInHomeSafe()
                                    CrewShareHelper.shareText(
                                        context,
                                        "Home Safe",
                                        "${uiState.settings.myName} made it home safe!"
                                    )
                                },
                                shape = RoundedCornerShape(22.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (mapTokens.isSunny) mapTokens.statusHomeBg else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (mapTokens.isSunny) mapTokens.statusHomeText else MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("map_home_safe_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Home safe", maxLines = 1)
                            }
                        }

                        // Drop a meetup pin row
                        Surface(
                            onClick = { openWithLocation("come") { showComeThroughDialog = true } },
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("map_come_through_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NearMe,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Drop a meetup pin",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Latest Home Safe check-in
                        uiState.recentHomeSafe.firstOrNull()?.let { latest ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${latest.friendName} made it home safe",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatTimeOnly(latest.createdAtMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Our Spots section (only ONE Add Spot action)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Our Spots",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.spots.isNotEmpty()) {
                        TextButton(
                            onClick = { openWithLocation("spot") { showSpotDialog = true } },
                            modifier = Modifier.testTag("add_spot_button")
                        ) {
                            Text("Add Spot", color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                }
            }

            if (uiState.spots.isEmpty()) {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        CrewEmptyCard(
                            icon = Icons.Default.Place,
                            title = "No spots yet",
                            subtitle = "Save favorite hangouts to pin them on the map.",
                            ctaLabel = "Add Spot",
                            onCta = { openWithLocation("spot") { showSpotDialog = true } }
                        )
                    }
                }
            } else {
                items(uiState.spots, key = { it.id }) { spot ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        SpotCard(
                            spot = spot,
                            onNavigate = { CrewShareHelper.openInMaps(context, spot.latitude, spot.longitude, spot.name) },
                            onShare = {
                                val link = CrewShareHelper.mapsShareLink(spot.latitude, spot.longitude, spot.name)
                                CrewShareHelper.shareText(
                                    context,
                                    spot.name,
                                    "${spot.spotCategory.emoji} ${spot.name} (${spot.ratingInt}★)\n${spot.note}\n$link"
                                )
                            },
                            onDelete = { viewModel.deleteSpot(spot.id) }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showLiveDialog) {
        LiveOutDialog(
            onDismiss = { showLiveDialog = false },
            onConfirm = { status, minutes ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                viewModel.startLiveOut(status, minutes, loc?.latitude, loc?.longitude)
                showLiveDialog = false
            }
        )
    }

    if (showComeThroughDialog) {
        ComeThroughDialog(
            onDismiss = { showComeThroughDialog = false },
            onConfirm = { place, minutes ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                viewModel.dropComeThrough(place, minutes, loc?.latitude, loc?.longitude)
                val link = CrewShareHelper.mapsShareLink(loc?.latitude, loc?.longitude, place)
                CrewShareHelper.shareText(
                    context,
                    "Come Through!",
                    "📣 Pull up! I'm at $place for the next $minutes mins.\n$link"
                )
                showComeThroughDialog = false
            }
        )
    }

    if (showSpotDialog) {
        AddSpotDialog(
            onDismiss = { showSpotDialog = false },
            onSave = { name, category, note, rating ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                viewModel.addSpot(name, category, note, rating, loc?.latitude, loc?.longitude)
                showSpotDialog = false
            }
        )
    }
}

@Composable
private fun InteractiveCrewMap(
    pins: List<MapPinNode>,
    selectedPinId: String?,
    onSelectPin: (MapPinNode) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val mapTokens = CrewTheme.tokens
    val bg = mapTokens.mapBg
    val roadColor = if (mapTokens.isSunny) mapTokens.mapRoad else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val parkColor = if (mapTokens.isSunny) mapTokens.mapPark else MintPulse.copy(alpha = 0.08f)
    val waterColor = if (mapTokens.isSunny) mapTokens.mapWater else ElectricSky.copy(alpha = 0.10f)

    BoxWithConstraints(modifier = modifier.clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = bg)
            // Park patches
            drawRoundRect(
                color = parkColor,
                topLeft = Offset(size.width * 0.06f, size.height * 0.12f),
                size = Size(size.width * 0.26f, size.height * 0.30f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            drawRoundRect(
                color = parkColor,
                topLeft = Offset(size.width * 0.64f, size.height * 0.52f),
                size = Size(size.width * 0.28f, size.height * 0.34f),
                cornerRadius = CornerRadius(28f, 28f)
            )
            // Stylized winding river
            val river = Path().apply {
                moveTo(0f, size.height * 0.72f)
                cubicTo(
                    size.width * 0.28f, size.height * 0.58f,
                    size.width * 0.56f, size.height * 0.88f,
                    size.width, size.height * 0.42f
                )
            }
            drawPath(river, color = waterColor, style = Stroke(width = 28f))

            // Subtle city grid
            for (i in 1..5) {
                val x = size.width * (i / 6f)
                drawLine(roadColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2f)
            }
            for (j in 1..4) {
                val y = size.height * (j / 5f)
                drawLine(roadColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
            }
            // Diagonal boulevard
            drawLine(
                color = roadColor.copy(alpha = 0.45f),
                start = Offset(0f, size.height * 0.24f),
                end = Offset(size.width, size.height * 0.78f),
                strokeWidth = 6f
            )

            // Pulsing beacon rings for live pins
            pins.filter { it.isPulsing }.forEach { pin ->
                val center = Offset(pin.mapX * size.width, pin.mapY * size.height)
                drawCircle(
                    color = pin.accent.copy(alpha = pulseAlpha),
                    radius = 22f * pulseScale,
                    center = center
                )
            }
        }

        if (pins.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap \"I'm Out\", add a Spot, or pin a Memory to light up the map.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            pins.forEach { pin ->
                val isSelected = pin.id == selectedPinId
                val xPx = (pin.mapX * widthPx).roundToInt() - 42
                val yPx = (pin.mapY * heightPx).roundToInt() - 42
                Box(
                    modifier = Modifier
                        .offset { IntOffset(xPx.coerceAtLeast(0), yPx.coerceAtLeast(0)) }
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelectPin(pin) },
                    contentAlignment = Alignment.Center
                ) {
                    if (pin.isMemberPin) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 40.dp else 34.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.5.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            EmojiAvatar(
                                emoji = pin.emoji,
                                colorIndex = (pin.memberName.hashCode() and 0x7fffffff) % 6,
                                size = if (isSelected) 36.dp else 30.dp,
                                photoUri = pin.memberPhotoUrl,
                                userId = pin.memberUserId,
                                displayName = pin.memberName,
                                defaultAvatarChoice = pin.memberAvatarChoice
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 38.dp else 32.dp)
                                .clip(CircleShape)
                                .background(pin.accent.copy(alpha = if (isSelected) 0.95f else 0.85f))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.5.dp,
                                    color = Color.White,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(pin.emoji, fontSize = 15.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotCard(
    spot: SpotEntity,
    onNavigate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = if (spot.spotCategory == SpotCategory.AVOID) SoftRose else GoldenAmber
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiAvatar(
                emoji = spot.spotCategory.emoji,
                colorIndex = if (spot.spotCategory == SpotCategory.AVOID) 4 else 2,
                showEmojiOnly = true
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = spot.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    TagPill(text = spot.spotCategory.label, accent = accent)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(spot.ratingInt) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = GoldenAmber,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "by ${spot.addedBy}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (spot.note.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = spot.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onNavigate) {
                Icon(Icons.Default.Navigation, contentDescription = "Open spot in Maps", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Default.Share, contentDescription = "Share spot", modifier = Modifier.size(20.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete spot", modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveOutDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int?) -> Unit
) {
    var status by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf<Int?>(60) }
    val presets = listOf("Grabbing coffee ☕", "At the mall 🛍️", "On the way 🚗", "Food trip! 🍜")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Go Live: \"I'm Out\"") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Share your status with an auto-stop timer. You're always in control.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = status,
                    onValueChange = { status = it },
                    label = { Text("What are you up to?") },
                    placeholder = { Text("e.g., Grabbing iced coffee") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = status == preset,
                            onClick = { status = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                Text("Auto-stop after", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60 to "1 hour", 180 to "3 hours", null to "Until off").forEach { (mins, label) ->
                        FilterChip(
                            selected = duration == mins,
                            onClick = { duration = mins },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(status.ifBlank { "Out & about" }, duration) }) {
                Text("Go Live")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComeThroughDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    var place by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(45) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Drop \"Come Through\" Pin") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text("Where are you?") },
                    placeholder = { Text("e.g., Rooftop café, Park bench") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Here for", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60, 120).forEach { m ->
                        FilterChip(
                            selected = minutes == m,
                            onClick = { minutes = m },
                            label = { Text("${m}m") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(place.trim(), minutes) },
                enabled = place.isNotBlank()
            ) {
                Text("Pin & Share")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSpotDialog(
    onDismiss: () -> Unit,
    onSave: (String, SpotCategory, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SpotCategory.CAFE) }
    var rating by remember { mutableIntStateOf(5) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save to \"Our Spots\"") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Place Name") },
                    placeholder = { Text("e.g., Corner Ramen House") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SpotCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("${cat.emoji} ${cat.label}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Crew Note (Optional)") },
                    placeholder = { Text("e.g., Order the garlic fries, tight parking") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Crew Rating", style = MaterialTheme.typography.labelLarge)
                Row {
                    (1..5).forEach { star ->
                        IconButton(onClick = { rating = star }) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) GoldenAmber else MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), category, note.trim(), rating) },
                enabled = name.isNotBlank()
            ) {
                Text("Save Spot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
