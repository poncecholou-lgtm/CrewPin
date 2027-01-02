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
import com.example.ui.theme.crewCardShadow
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.DelayedMapListener
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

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
    var selectedClusterPins by remember { mutableStateOf<List<MapPinNode>>(emptyList()) }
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

    val mapTokens = CrewTheme.tokens
    val uiPrefs = remember(context) { context.getSharedPreferences("crewpin_ui_prefs", android.content.Context.MODE_PRIVATE) }
    var hasDroppedPinOnce by remember { mutableStateOf(uiPrefs.getBoolean("map_has_dropped_pin", false)) }
    val mapOpenCount = remember(uiPrefs) {
        val next = uiPrefs.getInt("map_open_count", 0) + 1
        uiPrefs.edit().putInt("map_open_count", next).apply()
        next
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
                        accent = mapTokens.onlineDot,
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
                        accent = mapTokens.primary,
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
                        accent = mapTokens.liveCoral,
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
                        accent = if (spot.spotCategory == SpotCategory.AVOID) mapTokens.liveCoral else mapTokens.starYellow,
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

    var sheetSnap by remember { mutableIntStateOf(0) } // 0 = collapsed, 1 = half, 2 = full
    var recenterSignal by remember { mutableIntStateOf(0) }
    var zoomDeltaSignal by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var zoomSeq by remember { mutableIntStateOf(0) }
    LaunchedEffect(selectedPin, selectedClusterPins) {
        if (selectedPin != null || selectedClusterPins.isNotEmpty()) sheetSnap = 1
    }

    val userLastLoc = remember(hasLocPerm, context) {
        CrewShareHelper.getBestLastKnownLocation(context)
    }
    val userGeoPoint = remember(userLastLoc) {
        userLastLoc?.let { GeoPoint(it.latitude, it.longitude) }
    }
    val anchorGeoPoint = remember(filteredPins, userGeoPoint) {
        val firstRealPin = filteredPins.firstOrNull { it.lat != null && it.lng != null }
        val firstLat = firstRealPin?.lat
        val firstLng = firstRealPin?.lng
        when {
            firstLat != null && firstLng != null -> GeoPoint(firstLat, firstLng)
            userGeoPoint != null -> userGeoPoint
            else -> GeoPoint(14.5995, 120.9842)
        }
    }

    val activeLive = uiState.activeLiveOut
    val sheetMaxHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.48f).coerceIn(220.dp, 420.dp)
    val topScrimColor = if (mapTokens.isSunny) mapTokens.background else MaterialTheme.colorScheme.surface

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (mapTokens.isSunny) mapTokens.background else MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        // Full-screen interactive OpenStreetMap view (soft styled for Sunny, dark for Midnight)
        InteractiveCrewMap(
            pins = filteredPins,
            anchorPoint = anchorGeoPoint,
            userLocation = userGeoPoint,
            hasSelfLivePin = filteredPins.any { it.isSelfLive },
            selectedPinId = selectedPin?.id,
            droppedPinPoint = droppedGeoPoint,
            recenterSignal = recenterSignal,
            zoomDeltaSignal = zoomDeltaSignal,
            onSelectPin = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                droppedGeoPoint = null
                selectedClusterPins = emptyList()
                selectedPin = it
            },
            onSelectCluster = { clusterPins ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                droppedGeoPoint = null
                selectedPin = null
                selectedClusterPins = clusterPins
            },
            onLongPressMap = { geo ->
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                selectedPin = null
                selectedClusterPins = emptyList()
                droppedGeoPoint = geo
                if (!hasDroppedPinOnce) {
                    hasDroppedPinOnce = true
                    uiPrefs.edit().putBoolean("map_has_dropped_pin", true).apply()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Soft shade behind top controls for clear contrast over street labels
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(172.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            topScrimColor.copy(alpha = if (mapTokens.isSunny) 0.84f else 0.78f),
                            topScrimColor.copy(alpha = if (mapTokens.isSunny) 0.45f else 0.36f),
                            Color.Transparent
                        )
                    )
                )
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

            if (droppedGeoPoint == null && !hasDroppedPinOnce && mapOpenCount <= 3) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("map_drop_pin_hint_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Place,
                            contentDescription = null,
                            tint = mapTokens.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Long-press anywhere to drop a pin",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (mapTokens.isSunny) mapTokens.text else MaterialTheme.colorScheme.onSurface
                        )
                    }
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Required map attribution credit in the corner right above the sheet
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.Start
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = (if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.86f),
                    border = BorderStroke(0.5.dp, if (mapTokens.isSunny) mapTokens.border else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.testTag("map_attribution_badge")
                ) {
                    Text(
                        text = CrewMapTileSources.ATTRIBUTION,
                        fontSize = 9.5.sp,
                        color = mapTokens.muted,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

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
                val remainingMins = activeLive.expiresAtMs?.let {
                    ((it - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
                }
                val spotBannerText = if (remainingMins != null) {
                    "Shared your spot for $remainingMins min"
                } else {
                    "Shared your spot until off"
                }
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
                            text = spotBannerText,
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
                            .clickable { sheetSnap = (sheetSnap + 1) % 3 }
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
                            contentDescription = when (sheetSnap) {
                                0 -> "Expand map sheet to half"
                                1 -> "Expand map sheet to full"
                                else -> "Collapse map sheet"
                            },
                            tint = mapTokens.muted,
                            size = 14.dp,
                            modifier = Modifier.rotate(if (sheetSnap > 0) 180f else 0f)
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
                                Text("Share spot", fontSize = 14.sp, maxLines = 1, fontWeight = FontWeight.SemiBold)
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
                                    CrewIcon("share", contentDescription = "Share location link", tint = mapTokens.accentText, size = 17.dp)
                                } else {
                                    Icon(Icons.Default.Share, contentDescription = "Share location link", modifier = Modifier.size(18.dp))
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

                    // Expandable pin details & saved spots list (3 snap heights: collapsed, half, full)
                    AnimatedVisibility(visible = sheetSnap > 0) {
                        val targetMax = if (sheetSnap == 1) (sheetMaxHeight * 0.6f).coerceAtLeast(180.dp) else sheetMaxHeight
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = targetMax),
                            contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedClusterPins.size > 1) {
                                item(key = "cluster_header") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${selectedClusterPins.size} grouped pins here",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = mapTokens.accentText
                                        )
                                        TextButton(onClick = { selectedClusterPins = emptyList() }) {
                                            Text("Clear", fontSize = 12.sp, color = mapTokens.muted)
                                        }
                                    }
                                }
                                items(selectedClusterPins, key = { "cluster_item_${it.id}" }) { cPin ->
                                    Surface(
                                        onClick = {
                                            selectedClusterPins = emptyList()
                                            selectedPin = cPin
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (mapTokens.isSunny) mapTokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (mapTokens.isSunny) mapTokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (cPin.isMemberPin) {
                                                EmojiAvatar(
                                                    emoji = cPin.emoji,
                                                    colorIndex = (cPin.memberName.hashCode() and 0x7fffffff) % 6,
                                                    size = 32.dp,
                                                    photoUri = cPin.memberPhotoUrl,
                                                    userId = cPin.memberUserId,
                                                    displayName = cPin.memberName,
                                                    defaultAvatarChoice = cPin.memberAvatarChoice
                                                )
                                            } else {
                                                Text(cPin.emoji, fontSize = 18.sp)
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cPin.title,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = mapTokens.text,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = cPin.subtitle,
                                                    fontSize = 11.sp,
                                                    color = mapTokens.muted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            CrewIcon("chevron-right", contentDescription = "Open pin", tint = mapTokens.muted, size = 16.dp)
                                        }
                                    }
                                }
                            }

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
                                val hasSpots = uiState.spots.isNotEmpty()
                                Surface(
                                    onClick = { openWithLocation("spot") { showSpotDialog = true } },
                                    enabled = hasSpots,
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (hasSpots) Modifier.minimumInteractiveComponentSize().testTag("add_spot_button") else Modifier)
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
                                        if (hasSpots) {
                                            Text(
                                                text = "Add spot",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = mapTokens.accentText
                                            )
                                        }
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
        val presetCoords = activeDialogCoords ?: userGeoPoint?.let { it.latitude to it.longitude }
        AddSpotSheet(
            pinnedCoords = presetCoords,
            fallbackCenter = anchorGeoPoint,
            onDismiss = {
                activeDialogCoords = null
                showSpotDialog = false
            },
            onSave = { name, category, note, rating, chosenLat, chosenLng ->
                val loc = CrewShareHelper.getBestLastKnownLocation(context)
                val finalLat = chosenLat ?: presetCoords?.first ?: loc?.latitude
                val finalLng = chosenLng ?: presetCoords?.second ?: loc?.longitude
                viewModel.addSpot(name, category, note, rating, finalLat, finalLng)
                activeDialogCoords = null
                droppedGeoPoint = null
                showSpotDialog = false
            }
        )
    }
}

@Composable
private fun InteractiveCrewMap(
    pins: List<MapPinNode>,
    anchorPoint: GeoPoint,
    userLocation: GeoPoint?,
    hasSelfLivePin: Boolean,
    selectedPinId: String?,
    droppedPinPoint: GeoPoint?,
    recenterSignal: Int,
    zoomDeltaSignal: Pair<Int, Int>?,
    onSelectPin: (MapPinNode) -> Unit,
    onSelectCluster: (List<MapPinNode>) -> Unit,
    onLongPressMap: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapTokens = CrewTheme.tokens
    val isDark = !mapTokens.isSunny
    val currentOnLongPress by rememberUpdatedState(onLongPressMap)
    val currentOnSelectPin by rememberUpdatedState(onSelectPin)
    val currentOnSelectCluster by rememberUpdatedState(onSelectCluster)
    var currentZoom by remember { mutableDoubleStateOf(14.5) }
    var memberBitmaps by remember { mutableStateOf<Map<String, Bitmap>>(emptyMap()) }

    // Configure OSMDroid disk cache strictly inside app cacheDir (zero storage permissions)
    remember(context) {
        val osmdroidBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = File(osmdroidBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
            userAgentValue = "CrewPin/0.4.1 (android; ${context.packageName})"
            tileFileSystemCacheMaxBytes = 64L * 1024L * 1024L
            tileFileSystemCacheTrimBytes = 48L * 1024L * 1024L
        }
    }

    // Load member avatar photos asynchronously for map pins
    val photoUrls = remember(pins) {
        pins.filter { it.isMemberPin && !it.memberPhotoUrl.isNullOrBlank() }
            .mapNotNull { it.memberPhotoUrl }
            .distinct()
    }
    LaunchedEffect(photoUrls, context) {
        photoUrls.forEach { url ->
            if (!memberBitmaps.containsKey(url)) {
                runCatching {
                    val req = ImageRequest.Builder(context)
                        .data(url)
                        .size(128)
                        .allowHardware(false)
                        .build()
                    val result = context.imageLoader.execute(req)
                    val bmp = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                    if (bmp != null) {
                        memberBitmaps = memberBitmaps + (url to bmp)
                    }
                }
            }
        }
    }

    val loadingBgArgb = (if (mapTokens.isSunny) mapTokens.background else MaterialTheme.colorScheme.surfaceContainerHigh).toArgb()
    val loadingLineArgb = (if (mapTokens.isSunny) mapTokens.border.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)).toArgb()

    val mapView = remember {
        MapView(context).apply {
            setBackgroundColor(loadingBgArgb)
            setTileSource(CrewMapTileSources.openStreetMap)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 20.0
            val isLowEndMap = com.example.CrewPinApplication.detectLowEndDevice(context)
            tileProvider.ensureCapacity(if (isLowEndMap) 18 else 30)
            overlayManager.tilesOverlay.apply {
                setColorFilter(
                    if (isDark) CrewMapTileSources.buildMidnightTileColorFilter()
                    else CrewMapTileSources.buildSunnyTileColorFilter()
                )
                loadingBackgroundColor = loadingBgArgb
                loadingLineColor = loadingLineArgb
            }
            controller.setZoom(14.5)
            controller.setCenter(anchorPoint)
            addMapListener(
                DelayedMapListener(
                    object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean = false
                        override fun onZoom(event: ZoomEvent?): Boolean {
                            val z = event?.zoomLevel ?: zoomLevelDouble
                            if (abs(z - currentZoom) >= 0.35) {
                                currentZoom = z
                            }
                            return false
                        }
                    },
                    120L
                )
            )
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

    // Apply light soft Sunny styling or cool dark Midnight styling over free OpenStreetMap tiles
    LaunchedEffect(isDark, loadingBgArgb, loadingLineArgb, mapView) {
        if (mapView.tileProvider.tileSource.name() != CrewMapTileSources.openStreetMap.name()) {
            mapView.setTileSource(CrewMapTileSources.openStreetMap)
        }
        mapView.setBackgroundColor(loadingBgArgb)
        mapView.overlayManager.tilesOverlay.apply {
            setColorFilter(
                if (isDark) CrewMapTileSources.buildMidnightTileColorFilter()
                else CrewMapTileSources.buildSunnyTileColorFilter()
            )
            loadingBackgroundColor = loadingBgArgb
            loadingLineColor = loadingLineArgb
        }
        mapView.invalidate()
    }

    // Politely preload nearby tiles around the active anchor point into cacheDir (skip on low-RAM devices)
    LaunchedEffect(anchorPoint.latitude, anchorPoint.longitude, isDark, mapView) {
        if (!com.example.CrewPinApplication.detectLowEndDevice(context)) {
            preloadNearbyTiles(mapView, anchorPoint, mapView.zoomLevelDouble.roundToInt())
        }
    }

    LaunchedEffect(recenterSignal) {
        if (recenterSignal > 0) {
            val target = userLocation ?: anchorPoint
            mapView.controller.animateTo(target, 15.0, 450L)
        }
    }

    LaunchedEffect(zoomDeltaSignal) {
        val delta = zoomDeltaSignal?.second ?: return@LaunchedEffect
        if (delta > 0) mapView.controller.zoomIn() else mapView.controller.zoomOut()
    }

    val clusters = remember(pins, anchorPoint.latitude, anchorPoint.longitude, currentZoom) {
        clusterMapPins(
            pins = pins,
            anchorLat = anchorPoint.latitude,
            anchorLng = anchorPoint.longitude,
            zoomLevel = currentZoom,
            thresholdPx = 46.0
        )
    }

    val primaryColor = mapTokens.primary
    val dropColor = mapTokens.liveCoral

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

            // Draw own location dot when location is known and not already represented by a live self avatar pin
            if (userLocation != null && !hasSelfLivePin) {
                val meMarker = Marker(view).apply {
                    position = userLocation
                    title = "You"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = createMyLocationDotDrawable(view.context, primaryColor)
                    setOnMarkerClickListener { _, _ ->
                        view.controller.animateTo(userLocation, maxOf(view.zoomLevelDouble, 15.0), 350L)
                        true
                    }
                }
                view.overlays.add(meMarker)
            }

            // Render clustered avatar pins & spot pins
            clusters.forEach { cluster ->
                val geo = GeoPoint(cluster.centerLat, cluster.centerLng)
                if (cluster.isCluster) {
                    val hasMember = cluster.pins.any { it.isMemberPin }
                    val clusterMarker = Marker(view).apply {
                        position = geo
                        title = "${cluster.pins.size} pins"
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = createClusterPinDrawable(
                            context = view.context,
                            count = cluster.pins.size,
                            primaryColor = primaryColor,
                            hasMember = hasMember,
                            memberAccent = cluster.pins.first().accent
                        )
                        setOnMarkerClickListener { _, _ ->
                            currentOnSelectCluster(cluster.pins)
                            if (view.zoomLevelDouble < 17.5) {
                                view.controller.animateTo(geo, minOf(view.zoomLevelDouble + 1.8, 18.0), 350L)
                            } else {
                                view.controller.animateTo(geo, view.zoomLevelDouble, 300L)
                            }
                            true
                        }
                    }
                    view.overlays.add(clusterMarker)
                } else {
                    val pin = cluster.pins.first()
                    val isSelected = pin.id == selectedPinId
                    val marker = Marker(view).apply {
                        position = geo
                        title = pin.title
                        snippet = pin.subtitle
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = if (pin.isMemberPin) {
                            createCrewAvatarPinDrawable(
                                context = view.context,
                                initials = pin.shortLabel.ifBlank { pinInitials(pin.memberName) },
                                accentColor = pin.accent,
                                isSelected = isSelected,
                                isPulsing = pin.isPulsing,
                                photoBitmap = pin.memberPhotoUrl?.let { memberBitmaps[it] }
                            )
                        } else {
                            createSpotOrMemoryPinDrawable(
                                context = view.context,
                                accentColor = pin.accent,
                                isSelected = isSelected,
                                isSpot = pin.isSpotPin
                            )
                        }
                        setOnMarkerClickListener { _, _ ->
                            currentOnSelectPin(pin)
                            view.controller.animateTo(geo, maxOf(view.zoomLevelDouble, 15.0), 350L)
                            true
                        }
                    }
                    view.overlays.add(marker)
                }
            }

            if (droppedPinPoint != null) {
                val droppedMarker = Marker(view).apply {
                    position = droppedPinPoint
                    title = "Dropped pin"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = createDroppedPinDrawable(view.context, dropColor)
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

    val accent = if (spot.spotCategory == SpotCategory.AVOID) tokens.liveCoral else tokens.starYellow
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
                            tint = tokens.starYellow,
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

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun LiveOutDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, Int?) -> Unit
) {
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var status by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf<Int?>(60) }
    val presets = listOf("Grabbing coffee ☕", "At the mall 🛍️", "On the way 🚗", "Food trip! 🍜")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("live_out_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Share your spot",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = tokens.muted
                    )
                }
            }
            Text(
                text = "Save one spot on the map with an auto-stop timer. You're always in control.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = status,
                onValueChange = { status = it },
                label = { Text("What are you up to?") },
                placeholder = { Text("e.g., Grabbing iced coffee") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = status == preset,
                        onClick = { status = preset },
                        label = { Text(preset) }
                    )
                }
            }
            Text("Auto-stop after", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(60 to "1 hour", 180 to "3 hours", null to "Until off").forEach { (mins, label) ->
                    FilterChip(
                        selected = duration == mins,
                        onClick = { duration = mins },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onConfirm(status.ifBlank { "Out & about" }, duration) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("live_out_confirm_button")
                ) {
                    Text("Share spot", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun ComeThroughDialog(
    pinnedCoords: Pair<Double, Double>? = null,
    onDismiss: () -> Unit,
    onConfirm: (String, Int) -> Unit
) {
    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var place by remember { mutableStateOf("") }
    var minutes by remember { mutableIntStateOf(45) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("come_through_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Drop \"Come Through\" Pin",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = tokens.muted
                    )
                }
            }
            if (pinnedCoords != null) {
                Text(
                    text = "Using dropped pin (${String.format(Locale.US, "%.4f, %.4f", pinnedCoords.first, pinnedCoords.second)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.primary
                )
            }
            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text("Where are you?") },
                placeholder = { Text("e.g., Rooftop café, Park bench") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Here for", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(30, 45, 60, 120).forEach { m ->
                    FilterChip(
                        selected = minutes == m,
                        onClick = { minutes = m },
                        label = { Text("${m}m") }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onConfirm(place.trim(), minutes) },
                    enabled = place.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("come_through_confirm_button")
                ) {
                    Text("Pin & Share", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AddSpotSheet(
    pinnedCoords: Pair<Double, Double>?,
    fallbackCenter: GeoPoint,
    onDismiss: () -> Unit,
    onSave: (String, SpotCategory, String, Int, Double?, Double?) -> Unit
) {
    val context = LocalContext.current
    val tokens = CrewTheme.tokens
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(SpotCategory.CAFE) }
    var rating by remember { mutableIntStateOf(5) }
    var selectedCoords by remember {
        mutableStateOf(pinnedCoords ?: (fallbackCenter.latitude to fallbackCenter.longitude))
    }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }
    var searchAttempted by remember { mutableStateOf(false) }

    val runPlaceSearch: () -> Unit = {
        val q = searchQuery.trim()
        if (q.length >= 2) {
            scope.launch {
                isSearching = true
                searchAttempted = true
                searchResults = searchPlacesForSpot(context, q)
                isSearching = false
            }
        }
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(1000L)
        isSearching = true
        searchAttempted = true
        searchResults = searchPlacesForSpot(context, q)
        isSearching = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("save_spot_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Save to \"Our Spots\"",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = tokens.muted
                    )
                }
            }

            // Pin location preview map card
            SpotLocationPreview(
                lat = selectedCoords.first,
                lng = selectedCoords.second,
                isDark = !tokens.isSunny,
                pinColor = tokens.primary,
                loadingBg = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainerHigh,
                borderColor = if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant
            )

            // Place search field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isBlank()) {
                        searchResults = emptyList()
                        searchAttempted = false
                    }
                },
                label = { Text("Search a place") },
                placeholder = { Text("e.g., Ramen Nagi, BGC High Street") },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search places",
                        tint = tokens.muted
                    )
                },
                trailingIcon = {
                    if (isSearching) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = tokens.primary
                        )
                    } else if (searchQuery.isNotBlank()) {
                        TextButton(
                            onClick = runPlaceSearch,
                            modifier = Modifier.testTag("spot_search_submit_button")
                        ) {
                            Text("Find", color = tokens.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runPlaceSearch() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spot_place_search_input")
            )

            if (searchResults.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (tokens.isSunny) tokens.cardAlt else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (tokens.isSunny) tokens.border else MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        searchResults.forEachIndexed { idx, result ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        name = result.shortName
                                        selectedCoords = result.latitude to result.longitude
                                        searchQuery = result.shortName
                                        searchResults = emptyList()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Place,
                                    contentDescription = null,
                                    tint = tokens.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.shortName,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = result.displayName,
                                        fontSize = 11.sp,
                                        color = tokens.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (idx < searchResults.lastIndex) {
                                HorizontalDivider(color = if (tokens.isSunny) tokens.borderSubtle else MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }
            } else if (searchAttempted && !isSearching) {
                Text(
                    text = "No matching places found. You can still name and save this pin manually.",
                    fontSize = 11.sp,
                    color = tokens.muted
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Place Name") },
                placeholder = { Text("e.g., Corner Ramen House") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("spot_name_input")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SpotCategory.entries.forEach { cat ->
                    CrewChip(
                        label = "${cat.emoji} ${cat.label}",
                        selected = category == cat,
                        onClick = { category = cat }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Crew Note (Optional)") },
                placeholder = { Text("e.g., Order the garlic fries, tight parking") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Crew Rating",
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.text
                )
                Row {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { rating = star },
                            modifier = Modifier.testTag("spot_rating_star_$star")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$star stars",
                                tint = if (star <= rating) tokens.starYellow else tokens.border,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        onSave(
                            name.trim(),
                            category,
                            note.trim(),
                            rating,
                            selectedCoords.first,
                            selectedCoords.second
                        )
                    },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.primary,
                        contentColor = tokens.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_spot_confirm_button")
                ) {
                    Text("Save Spot", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SpotLocationPreview(
    lat: Double,
    lng: Double,
    isDark: Boolean,
    pinColor: Color,
    loadingBg: Color,
    borderColor: Color
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val point = remember(lat, lng) { GeoPoint(lat, lng) }
    val previewMap = remember {
        MapView(context).apply {
            setBackgroundColor(loadingBg.toArgb())
            setTileSource(CrewMapTileSources.openStreetMap)
            setMultiTouchControls(false)
            isClickable = false
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(15.5)
            controller.setCenter(point)
            overlayManager.tilesOverlay.apply {
                setColorFilter(
                    if (isDark) CrewMapTileSources.buildMidnightTileColorFilter()
                    else CrewMapTileSources.buildSunnyTileColorFilter()
                )
                loadingBackgroundColor = loadingBg.toArgb()
                loadingLineColor = borderColor.copy(alpha = 0.35f).toArgb()
            }
        }
    }
    DisposableEffect(lifecycleOwner, previewMap) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> previewMap.onResume()
                Lifecycle.Event.ON_PAUSE -> previewMap.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { previewMap.onDetach() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(126.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .background(loadingBg)
    ) {
        AndroidView(
            factory = { previewMap },
            modifier = Modifier.fillMaxSize(),
            update = { view ->
                view.controller.setCenter(point)
                view.overlays.clear()
                val marker = Marker(view).apply {
                    position = point
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = createDroppedPinDrawable(view.context, pinColor)
                }
                view.overlays.add(marker)
                view.invalidate()
            }
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = (if (!isDark) CrewTheme.tokens.card else MaterialTheme.colorScheme.surface).copy(alpha = 0.92f),
            border = BorderStroke(0.5.dp, borderColor),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = String.format(Locale.US, "%.4f, %.4f", lat, lng),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (!isDark) CrewTheme.tokens.text else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
