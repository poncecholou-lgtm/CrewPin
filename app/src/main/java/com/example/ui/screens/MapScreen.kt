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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.GradientDrawable
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale
import kotlin.math.abs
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
    val isSelfLive: Boolean = false,
    val isMemberPin: Boolean = false,
    val isSpotPin: Boolean = false,
    val isAvoidPin: Boolean = false,
    val shortLabel: String = "",
    val memberUserId: String = "",
    val memberName: String = "",
    val memberAvatarChoice: String = "",
    val memberPhotoUrl: String? = null
)

private fun pinInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "CR"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}

@Composable
fun MapScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onJumpToVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var hasLocPerm by remember { mutableStateOf(CrewShareHelper.hasLocationPermission(context)) }
    var pendingAction by remember { mutableStateOf<String?>(null) }

    var showLiveDialog by remember { mutableStateOf(false) }
    var showComeThroughDialog by remember { mutableStateOf(false) }
    var showSpotDialog by remember { mutableStateOf(false) }
    var selectedPin by remember { mutableStateOf<MapPinNode?>(null) }
    var droppedGeoPoint by remember { mutableStateOf<GeoPoint?>(null) }
    var activeDialogCoords by remember { mutableStateOf<Pair<Double, Double>?>(null) }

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
                        isSelfLive = true,
                        isMemberPin = true,
                        shortLabel = pinInitials(live.friendName),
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
                        shortLabel = pinInitials(ct.friendName),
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
                        badge = mem.tag,
                        shortLabel = "Mem"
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
                        badge = "${spot.ratingInt}★",
                        isSpotPin = true,
                        isAvoidPin = spot.spotCategory == SpotCategory.AVOID,
                        shortLabel = if (spot.spotCategory == SpotCategory.AVOID) "Avoid" else "Spot"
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

    val mapTokens = CrewTheme.tokens
    var sheetExpanded by remember { mutableStateOf(false) }
    var recenterSignal by remember { mutableIntStateOf(0) }
    var zoomDeltaSignal by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var zoomSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedPin) {
        if (selectedPin != null) sheetExpanded = true
    }

    val userLastLoc = remember(hasLocPerm, context) {
        CrewShareHelper.getBestLastKnownLocation(context)
    }
    val anchorGeoPoint = remember(filteredPins, userLastLoc) {
        val firstRealPin = filteredPins.firstOrNull { it.lat != null && it.lng != null }
        when {
            firstRealPin != null -> GeoPoint(firstRealPin.lat!!, firstRealPin.lng!!)
            userLastLoc != null -> GeoPoint(userLastLoc.latitude, userLastLoc.longitude)
            else -> GeoPoint(14.5995, 120.9842)
        }
    }

    val activeLive = uiState.activeLiveOut
    val sheetMaxHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.48f).coerceIn(220.dp, 420.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (mapTokens.isSunny) mapTokens.mapBg else MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        // Full-screen interactive OpenStreetMap view (never nested inside LazyColumn)
        InteractiveCrewMap(
            pins = filteredPins,
            anchorPoint = anchorGeoPoint,
            selectedPinId = selectedPin?.id,
            droppedPinPoint = droppedGeoPoint,
            recenterSignal = recenterSignal,
            zoomDeltaSignal = zoomDeltaSignal,
            onSelectPin = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                droppedGeoPoint = null
                selectedPin = it
            },
            onLongPressMap = { geo ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPin = null
                droppedGeoPoint = geo
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top overlay header & filter chips
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Map",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = mapTokens.text,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isOnline) {
                                        if (mapTokens.isSunny) mapTokens.onlineDot else MaterialTheme.colorScheme.primary
                                    } else {
                                        if (mapTokens.isSunny) mapTokens.liveCoral else MaterialTheme.colorScheme.error
                                    }
                                )
                        )
                        Text(
                            text = if (isOnline) "Synced" else "Offline",
                            fontSize = 12.sp,
                            color = mapTokens.muted
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("live" to "Live", "memories" to "Memories", "spots" to "Spots").forEach { (key, label) ->
                    val selected = mapFilter == key
                    Surface(
                        onClick = { mapFilter = if (selected) "all" else key },
                        shape = RoundedCornerShape(50),
                        color = if (selected) {
                            if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.primaryContainer
                        } else {
                            (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.94f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary
                            else if (mapTokens.isSunny) mapTokens.border
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_filter_$key")
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) {
                                if (mapTokens.isSunny) mapTokens.accentText else MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                mapTokens.muted
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (droppedGeoPoint == null) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Long-press anywhere to drop a pin",
                        fontSize = 11.sp,
                        color = mapTokens.muted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Right-side floating map controls (Zoom +, Zoom -, Recenter)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        zoomSeq += 1
                        zoomDeltaSignal = zoomSeq to 1
                    },
                    modifier = Modifier.testTag("map_zoom_in_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Zoom in",
                        tint = mapTokens.text
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        zoomSeq += 1
                        zoomDeltaSignal = zoomSeq to -1
                    },
                    modifier = Modifier.testTag("map_zoom_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Zoom out",
                        tint = mapTokens.text
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        recenterSignal += 1
                    },
                    modifier = Modifier.testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Recenter map on crew",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Collapsible bottom pin sheet anchored to bottom edge
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 700.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            droppedGeoPoint?.let { dropped ->
                val coordText = String.format(Locale.US, "%.4f, %.4f", dropped.latitude, dropped.longitude)
                val dropShape = RoundedCornerShape(16.dp)
                Surface(
                    shape = dropShape,
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surfaceContainerHigh).copy(alpha = 0.98f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .testTag("dropped_pin_action_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dropped pin",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = mapTokens.text
                                )
                                Text(
                                    text = coordText,
                                    fontSize = 11.sp,
                                    color = mapTokens.muted
                                )
                            }
                            IconButton(
                                onClick = { droppedGeoPoint = null },
                                modifier = Modifier.testTag("dropped_pin_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear dropped pin",
                                    tint = mapTokens.muted
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    activeDialogCoords = dropped.latitude to dropped.longitude
                                    showSpotDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dropped_pin_save_spot_button")
                            ) {
                                Text("Save spot", fontSize = 12.sp, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    activeDialogCoords = dropped.latitude to dropped.longitude
                                    showComeThroughDialog = true
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dropped_pin_meetup_button")
                            ) {
                                Text("Meetup", fontSize = 12.sp, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    CrewShareHelper.openDirections(context, dropped.latitude, dropped.longitude, "Dropped pin")
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dropped_pin_directions_button")
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Go", fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            if (activeLive != null) {
                val remainingLabel = activeLive.expiresAtMs?.let { formatRemaining(it) } ?: "Live"
                val liveShape = RoundedCornerShape(14.dp)
                Surface(
                    shape = liveShape,
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.96f),
                    border = if (mapTokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .then(if (mapTokens.isSunny) Modifier.crewCardShadow(liveShape, mapTokens) else Modifier)
                        .testTag("live_sharing_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = if (mapTokens.isSunny) mapTokens.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Sharing live · $remainingLabel",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = mapTokens.text,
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
                                fontSize = 13.sp,
                                color = if (mapTokens.isSunny) mapTokens.liveCoral else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = if (mapTokens.isSunny) mapTokens.background else MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = if (mapTokens.isSunny) BorderStroke(1.dp, mapTokens.border) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clickable { sheetExpanded = !sheetExpanded }
                            .testTag("map_sheet_handle"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outline)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${filteredPins.size} pins",
                            fontSize = 11.sp,
                            color = mapTokens.muted
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        CrewIcon(
                            name = "chevron-down",
                            contentDescription = if (sheetExpanded) "Collapse map sheet" else "Expand map sheet",
                            tint = mapTokens.muted,
                            size = 14.dp,
                            modifier = Modifier.rotate(if (sheetExpanded) 180f else 0f)
                        )
                    }

                    // Primary "I'm out" + Mint "Home safe" buttons always accessible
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
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("map_im_out_button")
                            ) {
                                if (mapTokens.isSunny) {
                                    CrewIcon("im-out", contentDescription = null, tint = mapTokens.onPrimary, size = 17.dp)
                                } else {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("I'm out", fontSize = 14.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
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
                                colors = if (mapTokens.isSunny) {
                                    ButtonDefaults.filledTonalButtonColors(
                                        containerColor = mapTokens.softAccent,
                                        contentColor = mapTokens.accentText
                                    )
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                            ) {
                                if (mapTokens.isSunny) {
                                    CrewIcon("share", contentDescription = null, tint = mapTokens.accentText, size = 17.dp)
                                } else {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share link", fontSize = 14.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("map_home_safe_button")
                        ) {
                            if (mapTokens.isSunny) {
                                CrewIcon("home-safe", contentDescription = null, tint = mapTokens.statusHomeText, size = 17.dp)
                            } else {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Home safe", fontSize = 14.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    // Expandable pin details & saved spots list (scrolls independently inside sheet)
                    AnimatedVisibility(visible = sheetExpanded) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = sheetMaxHeight),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            selectedPin?.let { pin ->
                                item(key = "selected_${pin.id}") {
                                    val pinCardShape = RoundedCornerShape(mapTokens.cardRadius)
                                    Surface(
                                        shape = pinCardShape,
                                        color = if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = if (mapTokens.isSunny) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = if (mapTokens.isSunny) Modifier.crewCardShadow(pinCardShape, mapTokens) else Modifier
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
                                                .padding(12.dp),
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
                                                    color = mapTokens.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (pin.isMemberPin) "${pin.subtitle} • Tap for profile" else pin.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = mapTokens.muted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    CrewShareHelper.openDirections(context, pin.lat, pin.lng, pin.title)
                                                },
                                                modifier = Modifier.testTag("selected_pin_directions_button")
                                            ) {
                                                Icon(
                                                    Icons.Default.Directions,
                                                    contentDescription = "Get directions",
                                                    tint = MaterialTheme.colorScheme.primary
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

                            item(key = "drop_meetup") {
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
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NearMe,
                                            contentDescription = null,
                                            tint = mapTokens.muted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Drop a meetup pin",
                                            fontSize = 13.sp,
                                            color = mapTokens.muted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        CrewIcon("chevron-right", contentDescription = null, tint = mapTokens.muted, size = 16.dp)
                                    }
                                }
                            }

                            uiState.recentHomeSafe.firstOrNull()?.let { latest ->
                                item(key = "latest_safe") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (mapTokens.isSunny) mapTokens.onlineDot else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "${latest.friendName} made it home safe",
                                            fontSize = 13.sp,
                                            color = mapTokens.text,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatTimeOnly(latest.createdAtMs),
                                            fontSize = 12.sp,
                                            color = mapTokens.muted
                                        )
                                    }
                                }
                            }

                            item(key = "spots_header") {
                                Surface(
                                    onClick = { openWithLocation("spot") { showSpotDialog = true } },
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_spot_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CrewIcon("nav-map", contentDescription = null, tint = mapTokens.muted, size = 17.dp)
                                        Text(
                                            text = "Our spots · ${uiState.spots.size} saved",
                                            fontSize = 13.sp,
                                            color = mapTokens.muted,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Add spot",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = mapTokens.accentText
                                        )
                                    }
                                }
                            }

                            if (uiState.spots.isEmpty()) {
                                item(key = "spots_empty") {
                                    CrewEmptyCard(
                                        icon = Icons.Default.Place,
                                        title = "No spots yet",
                                        subtitle = "Save favorite hangouts to pin them on the map.",
                                        ctaLabel = "Add Spot",
                                        onCta = { openWithLocation("spot") { showSpotDialog = true } }
                                    )
                                }
                            } else {
                                items(uiState.spots, key = { it.id }) { spot ->
                                    SpotCard(
                                        spot = spot,
                                        onDirections = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            CrewShareHelper.openDirections(context, spot.latitude, spot.longitude, spot.name)
                                        },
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
                    }
                }
            }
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
        val presetCoords = activeDialogCoords
        ComeThroughDialog(
            pinnedCoords = presetCoords,
            onDismiss = {
                activeDialogCoords = null
                showComeThroughDialog = false
            },
            onConfirm = { place, minutes ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                val finalLat = presetCoords?.first ?: loc?.latitude
                val finalLng = presetCoords?.second ?: loc?.longitude
                viewModel.dropComeThrough(place, minutes, finalLat, finalLng)
                val link = CrewShareHelper.mapsShareLink(finalLat, finalLng, place)
                CrewShareHelper.shareText(
                    context,
                    "Come Through!",
                    "📣 Pull up! I'm at $place for the next $minutes mins.\n$link"
                )
                activeDialogCoords = null
                droppedGeoPoint = null
                showComeThroughDialog = false
            }
        )
    }

    if (showSpotDialog) {
        val presetCoords = activeDialogCoords
        AddSpotDialog(
            pinnedCoords = presetCoords,
            onDismiss = {
                activeDialogCoords = null
                showSpotDialog = false
            },
            onSave = { name, category, note, rating ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                val finalLat = presetCoords?.first ?: loc?.latitude
                val finalLng = presetCoords?.second ?: loc?.longitude
                viewModel.addSpot(name, category, note, rating, finalLat, finalLng)
                activeDialogCoords = null
                droppedGeoPoint = null
                showSpotDialog = false
            }
        )
    }
}

private fun resolvePinGeoPoint(pin: MapPinNode, anchor: GeoPoint): GeoPoint {
    if (pin.lat != null && pin.lng != null) {
        return GeoPoint(pin.lat, pin.lng)
    }
    val offsetLat = (pin.mapY - 0.5f) * 0.024
    val offsetLng = (pin.mapX - 0.5f) * 0.024
    return GeoPoint(anchor.latitude + offsetLat, anchor.longitude + offsetLng)
}

@Composable
private fun InteractiveCrewMap(
    pins: List<MapPinNode>,
    anchorPoint: GeoPoint,
    selectedPinId: String?,
    droppedPinPoint: GeoPoint?,
    recenterSignal: Int,
    zoomDeltaSignal: Pair<Int, Int>?,
    onSelectPin: (MapPinNode) -> Unit,
    onLongPressMap: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapTokens = CrewTheme.tokens
    val isDark = !mapTokens.isSunny
    val currentOnLongPress by rememberUpdatedState(onLongPressMap)

    // Configure OSMDroid cache inside app cacheDir (zero storage permissions required)
    remember(context) {
        val osmdroidBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = File(osmdroidBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
            userAgentValue = "${context.packageName}/CrewPin"
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 20.0
            controller.setZoom(14.5)
            controller.setCenter(anchorPoint)
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mapView.onDetach() }
        }
    }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal > 0) {
            mapView.controller.animateTo(anchorPoint, 15.0, 450L)
        }
    }

    LaunchedEffect(zoomDeltaSignal) {
        val delta = zoomDeltaSignal?.second ?: return@LaunchedEffect
        if (delta > 0) mapView.controller.zoomIn() else mapView.controller.zoomOut()
    }

    LaunchedEffect(isDark, mapView) {
        val overlay = mapView.overlayManager.tilesOverlay
        if (isDark) {
            val matrix = ColorMatrix(
                floatArrayOf(
                    -0.78f, 0f, 0f, 0f, 215f,
                    0f, -0.78f, 0f, 0f, 218f,
                    0f, 0f, -0.72f, 0f, 224f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            overlay.setColorFilter(ColorMatrixColorFilter(matrix))
        } else {
            overlay.setColorFilter(null)
        }
        mapView.invalidate()
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.testTag("crew_osm_map_view"),
        update = { view ->
            view.overlays.clear()
            // Capture long-press gestures anywhere on the street map to drop a pin
            val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
                override fun longPressHelper(p: GeoPoint?): Boolean {
                    if (p != null) {
                        currentOnLongPress(p)
                        return true
                    }
                    return false
                }
            })
            view.overlays.add(eventsOverlay)

            pins.forEach { pin ->
                val isSelected = pin.id == selectedPinId
                val geo = resolvePinGeoPoint(pin, anchorPoint)
                val marker = Marker(view).apply {
                    position = geo
                    title = pin.title
                    snippet = pin.subtitle
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    val dotPx = (if (isSelected) 34 else 26) * view.resources.displayMetrics.density
                    val borderColor = if (isSelected) android.graphics.Color.WHITE else android.graphics.Color.argb(235, 255, 255, 255)
                    val fillDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setSize(dotPx.toInt(), dotPx.toInt())
                        setColor(pin.accent.toArgb())
                        setStroke((if (isSelected) 4f else 2.5f).toInt() * view.resources.displayMetrics.density.toInt().coerceAtLeast(1), borderColor)
                    }
                    icon = fillDrawable
                    setOnMarkerClickListener { _, _ ->
                        onSelectPin(pin)
                        view.controller.animateTo(geo, maxOf(view.zoomLevelDouble, 14.5), 350L)
                        true
                    }
                }
                view.overlays.add(marker)
            }

            if (droppedPinPoint != null) {
                val droppedMarker = Marker(view).apply {
                    position = droppedPinPoint
                    title = "Dropped pin"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    val dotPx = (32 * view.resources.displayMetrics.density).toInt()
                    val fillDrawable = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setSize(dotPx, dotPx)
                        setColor(SunsetCoral.toArgb())
                        setStroke((3.5f * view.resources.displayMetrics.density).toInt().coerceAtLeast(2), android.graphics.Color.WHITE)
                    }
                    icon = fillDrawable
                }
                view.overlays.add(droppedMarker)
            }
            view.invalidate()
        }
    )
}

@Composable
private fun SpotCard(
    spot: SpotEntity,
    onDirections: () -> Unit,
    onNavigate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = CrewTheme.tokens
    if (tokens.isSunny) {
        val isAvoid = spot.spotCategory == SpotCategory.AVOID
        val tile = if (isAvoid) tokens.tilePink else tokens.tileYellow
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        Surface(
            shape = cardShape,
            color = tokens.card,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(tokens.tileRadius))
                        .background(tile.background),
                    contentAlignment = Alignment.Center
                ) {
                    CrewIcon(
                        name = if (isAvoid) "warning" else "nav-map",
                        contentDescription = null,
                        tint = tile.content,
                        size = 20.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = spot.name,
                            fontSize = 13.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tile.background
                        ) {
                            Text(
                                text = spot.spotCategory.label,
                                style = BadgeTextStyle,
                                color = tile.content,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${spot.ratingInt}/5 · by ${spot.addedBy}",
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        color = tokens.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (spot.note.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = spot.note,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = tokens.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDirections) {
                    Icon(
                        imageVector = Icons.Default.Directions,
                        contentDescription = "Directions to spot",
                        tint = tokens.accentText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(onClick = onNavigate) {
                    CrewIcon("my-location", contentDescription = "Open spot in Maps", tint = tokens.muted, size = 18.dp)
                }
                IconButton(onClick = onShare) {
                    CrewIcon("share", contentDescription = "Share spot", tint = tokens.muted, size = 18.dp)
                }
                IconButton(onClick = onDelete) {
                    CrewIcon("delete", contentDescription = "Delete spot", tint = tokens.muted, size = 18.dp)
                }
            }
        }
        return
    }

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
            IconButton(onClick = onDirections) {
                Icon(
                    Icons.Default.Directions,
                    contentDescription = "Directions to spot",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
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
    pinnedCoords: Pair<Double, Double>? = null,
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
                if (pinnedCoords != null) {
                    Text(
                        text = "Using dropped pin (${String.format(Locale.US, "%.4f, %.4f", pinnedCoords.first, pinnedCoords.second)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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
    pinnedCoords: Pair<Double, Double>? = null,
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
                if (pinnedCoords != null) {
                    Text(
                        text = "Using dropped pin (${String.format(Locale.US, "%.4f, %.4f", pinnedCoords.first, pinnedCoords.second)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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
