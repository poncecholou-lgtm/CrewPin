package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChatKind
import com.example.data.local.MemberProfileTarget as ProfileViewTarget
import com.example.data.local.CrewDoc
import com.example.data.local.CrewMessageEntity
import com.example.data.media.ChatAttachment
import com.example.data.media.ChatMediaHelper
import com.example.data.media.ChatMediaType
import com.example.data.media.PendingChatUpload
import com.example.data.media.isGifMediaHint
import com.example.data.media.VoiceMessagePlayer
import com.example.data.media.VoiceMessageRecorder
import com.example.data.media.parseChatAttachment
import com.example.ui.components.CrewAsyncImage
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.CrewPalette
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val STARTER_CHIPS = listOf(
    "Who's free?",
    "Drop a song",
    "On my way",
    "Home safe"
)

@Composable
private fun chatBackgroundTint(preset: Int): Color =
    CrewTheme.tokens.chatBackgroundTint(preset)

@Composable
fun CrewChatScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    onOpenMap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    var activeSender by remember(uiState.settings.myName) { mutableStateOf(uiState.settings.myName) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCrewQuickDialog by remember { mutableStateOf(false) }
    var showCrewSwitcherSheet by remember { mutableStateOf(false) }
    var lightboxImageUri by remember { mutableStateOf<String?>(null) }
    var showAttachStrip by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var expandedReactionMsgId by remember { mutableStateOf<String?>(null) }
    var emojiPickerMessage by remember { mutableStateOf<CrewMessageEntity?>(null) }
    var heldMessage by remember { mutableStateOf<CrewMessageEntity?>(null) }
    var heldMemberTarget by remember { mutableStateOf<MemberProfileTarget?>(null) }
    var replyingToMessage by remember { mutableStateOf<CrewMessageEntity?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }

    val voiceRecorder = remember(context) { VoiceMessageRecorder(context.applicationContext) }
    val voicePlayer = remember { VoiceMessagePlayer() }
    val isRecording by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val playingVoiceUri by voicePlayer.activeUri.collectAsStateWithLifecycle()
    val isVoiceLoading by voicePlayer.isLoading.collectAsStateWithLifecycle()
    val isVoicePlaying by voicePlayer.isPlaying.collectAsStateWithLifecycle()
    val voiceProgress by voicePlayer.progress.collectAsStateWithLifecycle()
    val voicePositionSec by voicePlayer.positionSec.collectAsStateWithLifecycle()
    val voiceErrorUri by voicePlayer.errorUri.collectAsStateWithLifecycle()
    val voiceErrorMessage by voicePlayer.errorMessage.collectAsStateWithLifecycle()
    val voicePlaybackSpeed by voicePlayer.playbackSpeed.collectAsStateWithLifecycle()
    val spotifyAuthState by viewModel.spotifyAuthState.collectAsStateWithLifecycle()
    val noteMusicPickerState by viewModel.noteMusicPickerState.collectAsStateWithLifecycle()
    val noteAudioState by viewModel.audioPlayerState.collectAsStateWithLifecycle()
    val draftChatMention by viewModel.draftChatMention.collectAsStateWithLifecycle()
    val pendingUploads by viewModel.pendingChatUploads.collectAsStateWithLifecycle()
    val pendingMessages by viewModel.pendingChatMessages.collectAsStateWithLifecycle()

    LaunchedEffect(draftChatMention) {
        val mention = draftChatMention?.trim().orEmpty()
        if (mention.isNotEmpty()) {
            val prefix = "@$mention "
            if (!draft.contains(prefix)) {
                draft = if (draft.isBlank()) prefix else "${draft.trimEnd()} $prefix"
            }
            viewModel.consumeDraftChatMention()
        }
    }

    val listState = rememberLazyListState()
    val shownMessages = remember(uiState.chatMessages) {
        uiState.visibleChatMessages.distinctBy { it.id.ifBlank { "${it.createdAtMs}_${it.senderName}_${it.content.hashCode()}" } }
    }
    val pinnedMessages = uiState.pinnedMessages
    var pinnedBannerIndex by remember { mutableStateOf(0) }
    var nowTypingMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var nowPresenceMs by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowPresenceMs = System.currentTimeMillis()
        }
    }
    val livePresences = remember(
        uiState.publicProfiles,
        uiState.chatMessages,
        uiState.friends,
        uiState.crews,
        uiState.activeCrew,
        uiState.settings.myName,
        uiState.settings.presenceStatus,
        uiState.settings.noteBubble,
        uiState.isDeviceOnline,
        uiState.isGuestMode,
        nowPresenceMs
    ) {
        uiState.memberPresencesAt(nowPresenceMs)
    }
    val onlineCount = remember(livePresences) {
        livePresences.count { it.isActuallyOnline }
    }

    val latestVisibleMessageMs = shownMessages.lastOrNull()?.createdAtMs ?: 0L
    LaunchedEffect(uiState.activeCrew?.id, latestVisibleMessageMs) {
        if (latestVisibleMessageMs > 0L) {
            viewModel.markChatReadReceipt(latestVisibleMessageMs)
        }
    }
    val lastOwnMessageId = remember(shownMessages, uiState.currentUserId, uiState.settings.myName) {
        shownMessages.lastOrNull { msg ->
            msg.userId == uiState.currentUserId ||
                (msg.userId.isBlank() && msg.senderName.equals(uiState.settings.myName, ignoreCase = true))
        }?.id
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* graceful: notifications stay off if denied */ }

    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            !com.example.notifications.CrewNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(uiState.typingStatuses) {
        if (uiState.typingStatuses.isNotEmpty()) {
            nowTypingMs = System.currentTimeMillis()
            while (true) {
                delay(2_000L)
                nowTypingMs = System.currentTimeMillis()
            }
        }
    }

    val activeTypers = remember(uiState.typingStatuses, nowTypingMs, uiState.currentUserId) {
        uiState.typingStatuses.filter { status ->
            status.isTyping &&
                status.userId != uiState.currentUserId &&
                status.userId !in uiState.myMutedUids &&
                !uiState.isHiddenMember(status.userId) &&
                (status.updatedAtMs == 0L || (nowTypingMs - status.updatedAtMs) <= 6_500L)
        }
    }

    // True while the user is at (or near) the bottom of the chat.
    // It changes only on user scrolls, so a newly added message cannot turn it off
    // before the auto-scroll check below runs.
    var stickToBottom by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.clearTypingStatus()
            voiceRecorder.cancelAndDelete()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (recordingSeconds < VoiceMessageRecorder.MAX_DURATION_SEC) {
                delay(1000L)
                recordingSeconds += 1
            }
            // Auto-send cleanly when hitting the 60s cap so audio never exceeds sync limits
            val saved = voiceRecorder.stopAndSave()
            if (saved != null) {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                val replyTarget = replyingToMessage
                replyingToMessage = null
                viewModel.sendChatMediaFromUri(
                    context = context.applicationContext,
                    type = ChatMediaType.VOICE,
                    label = "Voice Message",
                    sourceUriString = saved.first,
                    senderName = activeSender,
                    extensionHint = "m4a",
                    mimeTypeHint = "audio/mp4",
                    durationSec = saved.second,
                    replyToId = replyTarget?.id,
                    replyToSender = replyTarget?.senderName,
                    replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
                )
            }
        }
    }

    LaunchedEffect(uiState.activeCrew?.id) {
        replyingToMessage = null
        highlightedMessageId = null
        pinnedBannerIndex = 0
        stickToBottom = true
    }

    LaunchedEffect(highlightedMessageId) {
        if (highlightedMessageId != null) {
            delay(1400L)
            highlightedMessageId = null
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            expandedReactionMsgId = null
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            Triple(info.totalItemsCount, lastVisible, listState.isScrollInProgress)
        }.collect { (totalCount, lastVisible, scrolling) ->
            if (scrolling) {
                stickToBottom = totalCount == 0 || lastVisible >= totalCount - 1
            }
        }
    }

    LaunchedEffect(shownMessages.lastOrNull()?.id, shownMessages.size, pendingUploads.size, pendingMessages.size) {
        val total = shownMessages.size + pendingUploads.size + pendingMessages.size
        if (total > 0 && stickToBottom) {
            listState.animateScrollToItem(total - 1)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                val extHint = if (mime.contains("gif", ignoreCase = true)) "gif" else "jpg"
                ChatMediaHelper.copyUriToInternalMedia(context, uri, "img", extHint)
                    .onSuccess { copied ->
                        val replyTarget = replyingToMessage
                        replyingToMessage = null
                        viewModel.sendChatMediaFromUri(
                            context = context.applicationContext,
                            type = ChatMediaType.IMAGE,
                            label = copied.displayName,
                            sourceUriString = copied.internalUriString,
                            senderName = activeSender,
                            extensionHint = extHint,
                            mimeTypeHint = mime.ifBlank { "image/jpeg" },
                            sizeBytes = copied.sizeBytes,
                            replyToId = replyTarget?.id,
                            replyToSender = replyTarget?.senderName,
                            replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
                        )
                    }
                    .onFailure {
                        Toast.makeText(context, "Could not attach photo", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val mime = context.contentResolver.getType(uri).orEmpty()
                ChatMediaHelper.copyUriToInternalMedia(context, uri, "file", "bin")
                    .onSuccess { copied ->
                        val replyTarget = replyingToMessage
                        replyingToMessage = null
                        viewModel.sendChatMediaFromUri(
                            context = context.applicationContext,
                            type = ChatMediaType.FILE,
                            label = copied.displayName,
                            sourceUriString = copied.internalUriString,
                            senderName = activeSender,
                            extensionHint = copied.displayName.substringAfterLast('.', "bin"),
                            mimeTypeHint = mime.ifBlank { "application/octet-stream" },
                            sizeBytes = copied.sizeBytes,
                            replyToId = replyTarget?.id,
                            replyToSender = replyTarget?.senderName,
                            replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
                        )
                    }
                    .onFailure {
                        Toast.makeText(context, "Could not attach file", Toast.LENGTH_SHORT).show()
                    }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (saved && file != null && file.exists()) {
            val replyTarget = replyingToMessage
            replyingToMessage = null
            viewModel.sendChatMediaFromUri(
                context = context.applicationContext,
                type = ChatMediaType.CAMERA,
                label = "Camera Photo",
                sourceUriString = Uri.fromFile(file).toString(),
                senderName = activeSender,
                extensionHint = "jpg",
                mimeTypeHint = "image/jpeg",
                sizeBytes = file.length(),
                replyToId = replyTarget?.id,
                replyToSender = replyTarget?.senderName,
                replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
            )
        } else {
            runCatching { file?.delete() }
        }
    }

    val launchCamera: () -> Unit = {
        runCatching {
            val (file, contentUri) = ChatMediaHelper.createCameraCaptureTarget(context)
            pendingCameraFile = file
            cameraLauncher.launch(contentUri)
        }.onFailure {
            Toast.makeText(context, "Camera isn't available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
        else Toast.makeText(context, "Camera permission is needed to take photos", Toast.LENGTH_SHORT).show()
    }

    val startVoiceRecording: () -> Unit = {
        voicePlayer.stop()
        voiceRecorder.startRecording()
            .onSuccess {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
            }
            .onFailure { err ->
                val detail = err.localizedMessage?.takeIf { it.isNotBlank() } ?: "Microphone busy or unavailable."
                Toast.makeText(context, "Could not start voice recording: $detail", Toast.LENGTH_LONG).show()
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startVoiceRecording()
        else Toast.makeText(context, "Microphone permission is needed for voice messages", Toast.LENGTH_SHORT).show()
    }

    val bgTint = chatBackgroundTint(uiState.settings.chatBgPreset)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val showSideRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Side server rail only on wide screens / tablets so phones get full-width chat
            if (showSideRail) {
                CrewServerRail(
                    crews = uiState.crews,
                    activeCrewId = uiState.activeCrew?.id,
                    fallbackCrewName = uiState.settings.crewName,
                    onSelectCrew = { crewId -> viewModel.selectCrew(crewId) },
                    onAddCrewClick = { showCrewQuickDialog = true }
                )
            }

            // Main Chat Pane
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(bgTint)
            ) {
                val tokens = CrewTheme.tokens
                // Sub-bar: crew chip (soft purple pill) + "3 online" (muted) + "New Note" purple pill button
                Surface(color = tokens.background) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = if (tokens.isSunny) 16.dp else 12.dp,
                                end = if (tokens.isSunny) 16.dp else 12.dp,
                                bottom = if (tokens.isSunny) 10.dp else 2.dp,
                                top = if (tokens.isSunny) 0.dp else 2.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!showSideRail) {
                            val activeName = uiState.activeCrew?.name ?: uiState.settings.crewName
                            Surface(
                                onClick = { showCrewSwitcherSheet = true },
                                shape = RoundedCornerShape(if (tokens.isSunny) 16.dp else 10.dp),
                                color = tokens.softAccent,
                                border = if (tokens.isSunny) null else BorderStroke(1.dp, tokens.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("crew_switcher_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (tokens.isSunny) 12.dp else 10.dp,
                                        vertical = if (tokens.isSunny) 6.dp else 5.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = activeName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = tokens.accentText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 132.dp)
                                    )
                                    CrewIcon(
                                        name = "chevron-down",
                                        contentDescription = "Switch crew",
                                        tint = tokens.accentText,
                                        size = 12.dp
                                    )
                                }
                            }
                        }
                        val onlineLabel = when {
                            uiState.isGuestMode || !uiState.isDeviceOnline -> "offline"
                            else -> "$onlineCount online"
                        }
                        Text(
                            text = if (tokens.isSunny) {
                                onlineLabel
                            } else {
                                "# general · $onlineLabel"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.muted,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.isActiveCrewMuted) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { viewModel.toggleActiveCrewMuted() }
                                    .testTag("chat_muted_indicator_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsOff,
                                        contentDescription = "Notifications muted, tap to unmute",
                                        tint = tokens.muted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Muted",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.muted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (tokens.isSunny) tokens.primary else MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { showNoteDialog = true }
                                .testTag("chat_post_note_chip")
                        ) {
                            Text(
                                text = "New Note",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (tokens.isSunny) tokens.onPrimary else tokens.text,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        if (!tokens.isSunny) {
                            IconButton(
                                onClick = {
                                    val recent = shownMessages.takeLast(10)
                                        .joinToString("\n") { "${it.senderEmoji} ${it.senderName}: ${it.content}" }
                                        .ifBlank { "Join ${uiState.settings.crewName} on CrewPin!" }
                                    CrewShareHelper.shareText(context, "${uiState.settings.crewName} Recap", recent)
                                },
                                modifier = Modifier.testTag("chat_share_recap_button")
                            ) {
                                CrewIcon(
                                    name = "share",
                                    contentDescription = "Share chat recap",
                                    tint = tokens.muted,
                                    size = 19.dp
                                )
                            }
                        }
                    }
                }

            ActiveStatusRowBar(
                presences = livePresences,
                myName = uiState.settings.myName,
                onUpdateMyStatus = { showStatusDialog = true },
                onReplyToFriendNote = { friendName, reply ->
                    viewModel.sendChat("Replied to $friendName's note: $reply", activeSender)
                },
                onLongClickMember = if (uiState.isCrewAdmin) {
                    { presence ->
                        resolveMemberProfileTarget(
                            uiState = uiState,
                            senderUserId = presence.userId,
                            senderName = presence.name,
                            senderEmoji = presence.emoji
                        )?.let { heldMemberTarget = it }
                    }
                } else null,
                onViewMemberProfile = { presence ->
                    viewModel.openMemberProfile(
                        ProfileViewTarget(
                            userId = presence.userId,
                            fallbackName = presence.name,
                            fallbackEmoji = presence.emoji,
                            fallbackAvatarChoice = uiState.resolveMemberAvatarChoice(presence.userId, presence.name),
                            fallbackPhotoUrl = uiState.resolveMemberPhotoUrl(presence.userId, presence.name),
                            originScreen = "notes"
                        )
                    )
                },
                resolveAvatarChoice = { presence ->
                    uiState.resolveMemberAvatarChoice(presence.userId, presence.name)
                },
                resolvePhotoUrl = { presence ->
                    uiState.resolveMemberPhotoUrl(presence.userId, presence.name) ?: presence.photoUri
                },
                modifier = if (tokens.isSunny) Modifier else Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )
            if (!tokens.isSunny) {
                HorizontalDivider(color = tokens.borderSubtle.copy(alpha = 0.55f))
            }

            PinnedMessagesBanner(
                pinnedMessages = pinnedMessages,
                currentIndex = pinnedBannerIndex,
                onCycleNext = {
                    if (pinnedMessages.isNotEmpty()) {
                        pinnedBannerIndex = (pinnedBannerIndex + 1) % pinnedMessages.size
                    }
                },
                onJumpToMessage = { target ->
                    val idx = shownMessages.indexOfFirst { it.id == target.id }
                    if (idx >= 0) {
                        scope.launch {
                            listState.animateScrollToItem(idx)
                            highlightedMessageId = target.id
                        }
                    } else {
                        Toast.makeText(context, "Pinned message not found", Toast.LENGTH_SHORT).show()
                    }
                },
                onUnpin = { target ->
                    viewModel.togglePinMessage(target)
                }
            )

            val failedUploadCount = pendingUploads.count { !it.errorMessage.isNullOrBlank() }
            val queuedTotal = pendingMessages.size + failedUploadCount
            if (queuedTotal > 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("chat_retry_queue_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$queuedTotal pending message${if (queuedTotal == 1) "" else "s"} in retry queue",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                viewModel.retryAllPendingSends(context.applicationContext)
                            },
                            modifier = Modifier.testTag("chat_retry_all_button")
                        ) {
                            Text("Retry all")
                        }
                    }
                }
            }

            if (shownMessages.isEmpty() && pendingUploads.isEmpty() && pendingMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!uiState.isLoading && !uiState.isGuestMode && uiState.activeCrew == null) {
                        val onboardingShape = RoundedCornerShape(tokens.cardRadius)
                        Surface(
                            shape = onboardingShape,
                            color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = if (tokens.isSunny) BorderStroke(1.dp, tokens.borderSubtle) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .crewCardShadow(onboardingShape, tokens)
                                .testTag("chat_no_crew_onboarding_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(tokens.tileRadius))
                                        .background(tokens.softAccent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CrewIcon(
                                        name = "nav-crew",
                                        contentDescription = null,
                                        tint = tokens.accentText,
                                        size = 24.dp
                                    )
                                }
                                Text(
                                    text = "Create or join your crew",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.text,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Start a new crew or paste a friend's invite link to unlock live chat, shared notes, map pins, and Soundtrip.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.muted,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showCrewQuickDialog = true },
                                        shape = RoundedCornerShape(22.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tokens.primary,
                                            contentColor = tokens.onPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .testTag("chat_onboarding_crew_button")
                                    ) {
                                        Text("Create / Join", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Welcome to #general",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Send messages, photos, camera snaps, files, or voice notes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                val nowMs = remember(shownMessages.size) { System.currentTimeMillis() }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_lazy_column"),
                    contentPadding = PaddingValues(
                        horizontal = if (tokens.isSunny) 16.dp else 0.dp,
                        vertical = 8.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (tokens.isSunny) 8.dp else 2.dp)
                ) {
                    itemsIndexed(
                        items = shownMessages,
                        key = { index, msg -> msg.id.ifBlank { "msg_${index}_${msg.createdAtMs}" } }
                    ) { index, msg ->
                        val showDateDivider = index == 0 ||
                            !isSameCalendarDay(shownMessages[index - 1].createdAtMs, msg.createdAtMs)
                        val showFullDate = isAtLeastTwoWeeksAgo(msg.createdAtMs, nowMs)
                        val dayLabel = remember(msg.createdAtMs, nowMs) {
                            when {
                                isSameCalendarDay(msg.createdAtMs, nowMs) -> "Today"
                                isSameCalendarDay(msg.createdAtMs, nowMs - 86_400_000L) -> "Yesterday"
                                else -> formatDateFull(msg.createdAtMs)
                            }
                        }
                        val attachment = remember(msg.refLabel, msg.content, msg.thumbUri) { parseChatAttachment(msg) }
                        val isMe = msg.senderName == uiState.settings.myName
                        val isAdminSender = msg.userId == uiState.activeCrew?.ownerId ||
                            uiState.activeCrew?.adminUids?.contains(msg.userId) == true ||
                            uiState.friends.any {
                                it.name == msg.senderName &&
                                    uiState.activeCrew?.adminUids?.contains("LOCAL_ADMIN:${it.id}") == true
                            }
                        val senderTarget = remember(msg.id, uiState.activeCrew, uiState.friends) {
                            if (uiState.isCrewAdmin) {
                                resolveMemberProfileTarget(
                                    uiState = uiState,
                                    senderUserId = msg.userId,
                                    senderName = msg.senderName,
                                    senderEmoji = msg.senderEmoji
                                )
                            } else null
                        }
                        val isHighlighted = highlightedMessageId == msg.id
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                        ) {
                            if (showDateDivider) {
                                ChatDateDivider(dateLabel = dayLabel)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isHighlighted) tokens.primary.copy(alpha = 0.14f)
                                        else Color.Transparent,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                            ) {
                                DiscordMessageRow(
                                        message = msg,
                                        attachment = attachment,
                                        onSwipeReply = {
                                            focusManager.clearFocus()
                                            expandedReactionMsgId = null
                                            replyingToMessage = msg
                                        },
                                        isMe = isMe,
                                        avatarPhotoUri = uiState.resolveMemberPhotoUrl(msg.userId, msg.senderName),
                                        avatarDefaultChoice = uiState.resolveMemberAvatarChoice(msg.userId, msg.senderName),
                                        isAdminSender = isAdminSender,
                                        showDate = showFullDate,
                                        showReactionPicker = expandedReactionMsgId == msg.id,
                                        onToggleReactionPicker = {
                                            expandedReactionMsgId = if (expandedReactionMsgId == msg.id) null else msg.id
                                        },
                                        onLongClickMessage = {
                                            focusManager.clearFocus()
                                            expandedReactionMsgId = null
                                            heldMessage = msg
                                        },
                                        onClickReplyQuote = {
                                            val targetId = msg.replyToId
                                            val targetIdx = if (!targetId.isNullOrBlank()) {
                                                shownMessages.indexOfFirst { it.id == targetId }
                                            } else -1
                                            if (targetIdx >= 0) {
                                                scope.launch {
                                                    listState.animateScrollToItem(targetIdx)
                                                    highlightedMessageId = targetId
                                                }
                                            } else {
                                                Toast.makeText(context, "Original message not found", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onOpenProfile = {
                                            focusManager.clearFocus()
                                            expandedReactionMsgId = null
                                            viewModel.openMemberProfile(
                                                ProfileViewTarget(
                                                    userId = msg.userId,
                                                    fallbackName = msg.senderName,
                                                    fallbackEmoji = msg.senderEmoji,
                                                    fallbackAvatarChoice = uiState.resolveMemberAvatarChoice(msg.userId, msg.senderName),
                                                    fallbackPhotoUrl = uiState.resolveMemberPhotoUrl(msg.userId, msg.senderName),
                                                    originScreen = "chat"
                                                )
                                            )
                                        },
                                        onLongClickProfile = if (senderTarget != null) {
                                            {
                                                focusManager.clearFocus()
                                                expandedReactionMsgId = null
                                                heldMemberTarget = senderTarget
                                            }
                                        } else null,
                                        isVoiceLoading = attachment != null && playingVoiceUri == attachment.uriString && isVoiceLoading,
                                        isVoiceActive = attachment != null && playingVoiceUri == attachment.uriString && isVoicePlaying,
                                        voiceProgress = if (attachment != null && playingVoiceUri == attachment.uriString) voiceProgress else 0f,
                                        voicePositionSec = if (attachment != null && playingVoiceUri == attachment.uriString) voicePositionSec else 0,
                                        voicePlaybackSpeed = voicePlaybackSpeed,
                                        voiceErrorMessage = if (attachment != null && voiceErrorUri == attachment.uriString) voiceErrorMessage else null,
                                        seenByNames = if (isMe && msg.id == lastOwnMessageId && msg.createdAtMs > 0L) {
                                            uiState.readReceipts
                                                .filter { it.userId != uiState.currentUserId && it.lastReadAtMs >= msg.createdAtMs }
                                                .map { it.displayName.ifBlank { "Member" } }
                                                .distinct()
                                        } else emptyList(),
                                        onOpenMap = onOpenMap,
                                        onReact = { emoji ->
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleReaction(msg, emoji)
                                            expandedReactionMsgId = null
                                        },
                                        onOpenFullEmojiPicker = {
                                            focusManager.clearFocus()
                                            expandedReactionMsgId = null
                                            emojiPickerMessage = msg
                                        },
                                        onImageClick = { uri -> lightboxImageUri = uri },
                                        onFileClick = { fileAtt ->
                                            if (!ChatMediaHelper.openFile(context, fileAtt.uriString, fileAtt.label)) {
                                                Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onVoiceToggle = { voiceAtt ->
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            voicePlayer.toggle(context, voiceAtt.uriString, scope)
                                        },
                                        onVoiceSeek = { fraction ->
                                            voicePlayer.seekTo(fraction)
                                        },
                                        onVoiceCycleSpeed = {
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            voicePlayer.cycleSpeed()
                                        }
                                    )
                            }
                        }
                    }

                    items(
                        items = pendingMessages.distinctBy { it.id },
                        key = { "pending_msg_${it.id}" }
                    ) { pendingMsg ->
                        PendingChatMessageRow(
                            pending = pendingMsg,
                            senderEmoji = uiState.settings.myEmoji,
                            avatarPhotoUri = uiState.settings.profilePhotoUri,
                            avatarDefaultChoice = uiState.settings.defaultAvatarChoice,
                            onRetry = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                viewModel.retryPendingChatMessage(pendingMsg.id)
                            },
                            onDismiss = {
                                viewModel.dismissPendingChatMessage(pendingMsg.id)
                            }
                        )
                    }

                    items(
                        items = pendingUploads.distinctBy { it.id },
                        key = { "pending_upload_${it.id}" }
                    ) { pending ->
                        PendingChatUploadRow(
                            pending = pending,
                            senderEmoji = uiState.settings.myEmoji,
                            avatarPhotoUri = uiState.settings.profilePhotoUri,
                            avatarDefaultChoice = uiState.settings.defaultAvatarChoice,
                            onRetry = {
                                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                viewModel.retryPendingChatUpload(context.applicationContext, pending.id)
                            },
                            onDismiss = {
                                viewModel.dismissPendingChatUpload(pending.id)
                            }
                        )
                    }
                }
            }

            // Composer & Media Strip — Sunny matches chat-sunny.png exactly; Midnight keeps surfaceContainer slab
            Surface(
                color = if (tokens.isSunny) tokens.background else MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = if (tokens.isSunny) 0.dp else 1.dp
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    AnimatedVisibility(visible = activeTypers.isNotEmpty()) {
                        LiveTypingIndicatorBar(
                            typingUsers = activeTypers,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    AnimatedVisibility(visible = replyingToMessage != null && !isRecording) {
                        val currentReply = replyingToMessage
                        if (currentReply != null) {
                            ComposerReplyPreviewBanner(
                                replyingTo = currentReply,
                                onCancel = { replyingToMessage = null },
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showAttachStrip && !isRecording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AttachOptionChip(
                                icon = Icons.Default.PhotoCamera,
                                label = "Camera",
                                testTag = "chat_attach_camera",
                                onClick = {
                                    showAttachStrip = false
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                        launchCamera()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }
                            )
                            AttachOptionChip(
                                icon = Icons.Default.Image,
                                label = "Photo",
                                testTag = "chat_attach_photo",
                                onClick = {
                                    showAttachStrip = false
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            )
                            AttachOptionChip(
                                icon = Icons.AutoMirrored.Filled.InsertDriveFile,
                                label = "File",
                                testTag = "chat_attach_file",
                                onClick = {
                                    showAttachStrip = false
                                    filePickerLauncher.launch(arrayOf("*/*"))
                                }
                            )
                            AttachOptionChip(
                                icon = Icons.Default.Mic,
                                label = "Voice",
                                testTag = "chat_attach_voice",
                                onClick = {
                                    showAttachStrip = false
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                        startVoiceRecording()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            )
                        }
                    }

                    if (!isRecording && shownMessages.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            STARTER_CHIPS.forEach { starter ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .clickable { viewModel.sendChat(starter, activeSender) }
                                ) {
                                    Text(
                                        text = starter,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isRecording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.errorContainer)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    voiceRecorder.cancelAndDelete()
                                },
                                modifier = Modifier.testTag("voice_cancel_button")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Cancel recording", tint = MaterialTheme.colorScheme.onErrorContainer)
                            }
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                            Text(
                                text = "Recording ${ChatMediaHelper.formatDuration(recordingSeconds)} / ${ChatMediaHelper.formatDuration(VoiceMessageRecorder.MAX_DURATION_SEC)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            FilledIconButton(
                                onClick = {
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                    val saved = voiceRecorder.stopAndSave()
                                    if (saved != null) {
                                        val replyTarget = replyingToMessage
                                        replyingToMessage = null
                                        viewModel.sendChatMediaFromUri(
                                            context = context.applicationContext,
                                            type = ChatMediaType.VOICE,
                                            label = "Voice Message",
                                            sourceUriString = saved.first,
                                            senderName = activeSender,
                                            extensionHint = voiceRecorder.lastOutputExtension(),
                                            mimeTypeHint = voiceRecorder.lastOutputMimeType(),
                                            durationSec = saved.second,
                                            replyToId = replyTarget?.id,
                                            replyToSender = replyTarget?.senderName,
                                            replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
                                        )
                                    } else {
                                        Toast.makeText(context, "Voice message too short", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.testTag("voice_send_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice message")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (tokens.isSunny) 8.dp else 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable { showAttachStrip = !showAttachStrip }
                                    .testTag("chat_attach_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                CrewIcon(
                                    name = if (showAttachStrip) "close" else "attach",
                                    contentDescription = if (showAttachStrip) "Hide attachments" else "Attach photo, camera, file, or voice",
                                    tint = tokens.muted,
                                    size = 20.dp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                            launchCamera()
                                        } else {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    }
                                    .testTag("chat_quick_camera"),
                                contentAlignment = Alignment.Center
                            ) {
                                CrewIcon(
                                    name = "camera",
                                    contentDescription = "Open camera",
                                    tint = tokens.muted,
                                    size = 20.dp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = tokens.inputBg,
                                border = BorderStroke(1.dp, tokens.border),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (draft.isEmpty()) {
                                        val replyTarget = replyingToMessage
                                        Text(
                                            text = if (replyTarget != null) "Reply to ${replyTarget.senderName}..." else "Message #general",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.navInactiveIcon,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = draft,
                                        onValueChange = { next ->
                                            draft = next
                                            viewModel.onChatDraftChanged(next)
                                        },
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = tokens.text),
                                        cursorBrush = SolidColor(tokens.primary),
                                        maxLines = 4,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("crew_chat_input")
                                    )
                                }
                            }
                            if (draft.isBlank()) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                                startVoiceRecording()
                                            } else {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        }
                                        .testTag("chat_quick_mic"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (tokens.isSunny) tokens.primary else MaterialTheme.colorScheme.surfaceContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CrewIcon(
                                            name = "voice",
                                            contentDescription = "Record voice message",
                                            tint = if (tokens.isSunny) tokens.onPrimary else tokens.text,
                                            size = 18.dp
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .clickable {
                                            val text = draft
                                            val replyTarget = replyingToMessage
                                            draft = ""
                                            replyingToMessage = null
                                            focusManager.clearFocus()
                                            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                            viewModel.sendChat(
                                                content = text,
                                                senderName = activeSender,
                                                replyToId = replyTarget?.id,
                                                replyToSender = replyTarget?.senderName,
                                                replyToPreview = replyTarget?.let { buildReplyPreviewText(it) }
                                            )
                                        }
                                        .testTag("crew_chat_send"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(tokens.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CrewIcon(
                                            name = "send",
                                            contentDescription = "Send message",
                                            tint = tokens.onPrimary,
                                            size = 18.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (lightboxImageUri != null) {
        Dialog(
            onDismissRequest = { lightboxImageUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CrewTheme.tokens.fullscreenScrim)
                    .clickable { lightboxImageUri = null }
            ) {
                CrewAsyncImage(
                    model = lightboxImageUri,
                    contentDescription = "Full screen image preview",
                    contentScale = ContentScale.Fit,
                    shape = RoundedCornerShape(0.dp),
                    showRetryText = true,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { lightboxImageUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    CrewIcon(
                        name = "close",
                        contentDescription = "Close preview",
                        tint = CrewTheme.tokens.whiteOnMedia,
                        size = 20.dp
                    )
                }
            }
        }
    }

    if (showStatusDialog) {
        InstagramNoteComposerDialog(
            authorName = uiState.settings.myName,
            authorEmoji = uiState.settings.myEmoji,
            authorPhotoUri = uiState.settings.profilePhotoUri,
            initialText = uiState.settings.noteBubble,
            initialCategory = "Doing",
            currentStatus = uiState.settings.presenceStatus,
            members = uiState.memberNames,
            spotifyState = spotifyAuthState,
            musicPickerState = noteMusicPickerState,
            audioState = noteAudioState,
            onOpenMusicPicker = { viewModel.loadNoteSongSuggestions() },
            onSearchSongs = { viewModel.searchNoteSongs(it) },
            onPreviewSong = { viewModel.toggleNoteSongPreview(it) },
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onToggleSpotifyAutoSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onRefreshSpotify = { viewModel.refreshSpotifyNowPlaying(manual = true) },
            onDismiss = {
                viewModel.stopAudioPreview()
                showStatusDialog = false
            },
            onShareNote = { text, category, author, status ->
                viewModel.stopAudioPreview()
                viewModel.shareNote(category, text, author, status)
                showStatusDialog = false
            }
        )
    }

    if (showNoteDialog) {
        InstagramNoteComposerDialog(
            authorName = activeSender,
            authorEmoji = uiState.settings.myEmoji,
            authorPhotoUri = uiState.settings.profilePhotoUri,
            initialText = "",
            initialCategory = "Life",
            currentStatus = uiState.settings.presenceStatus,
            members = uiState.memberNames,
            spotifyState = spotifyAuthState,
            musicPickerState = noteMusicPickerState,
            audioState = noteAudioState,
            onOpenMusicPicker = { viewModel.loadNoteSongSuggestions() },
            onSearchSongs = { viewModel.searchNoteSongs(it) },
            onPreviewSong = { viewModel.toggleNoteSongPreview(it) },
            onConnectSpotify = { viewModel.connectSpotifyWithAuth(context) },
            onToggleSpotifyAutoSync = { viewModel.setSpotifyAutoStreamSync(it) },
            onRefreshSpotify = { viewModel.refreshSpotifyNowPlaying(manual = true) },
            onDismiss = {
                viewModel.stopAudioPreview()
                showNoteDialog = false
            },
            onShareNote = { text, category, author, status ->
                viewModel.stopAudioPreview()
                viewModel.shareNote(category, text, author, status)
                showNoteDialog = false
            }
        )
    }

    if (showCrewSwitcherSheet) {
        CrewSwitcherBottomSheet(
            crews = uiState.crews,
            activeCrewId = uiState.activeCrew?.id,
            fallbackCrewName = uiState.settings.crewName,
            memberCount = uiState.memberNames.size,
            onSelectCrew = { crewId ->
                viewModel.selectCrew(crewId)
                showCrewSwitcherSheet = false
            },
            onAddCrewClick = {
                showCrewSwitcherSheet = false
                showCrewQuickDialog = true
            },
            onDismiss = { showCrewSwitcherSheet = false }
        )
    }

    if (showCrewQuickDialog) {
        QuickCrewSwitchDialog(
            defaultCurrency = uiState.settings.currencySymbol,
            onCreateCrew = { name ->
                viewModel.createCrew(name, uiState.settings.currencySymbol)
                showCrewQuickDialog = false
            },
            onJoinCrew = { code ->
                viewModel.joinCrewByCode(code)
                showCrewQuickDialog = false
            },
            onDismiss = { showCrewQuickDialog = false }
        )
    }

    val messageForActions = heldMessage
    if (messageForActions != null) {
        val isOwnMessage = if (uiState.isGuestMode) {
            messageForActions.userId == uiState.currentUserId ||
                messageForActions.senderName == uiState.settings.myName
        } else {
            messageForActions.userId == uiState.currentUserId
        }
        val attachment = parseChatAttachment(messageForActions)
        val canEdit = isOwnMessage && attachment == null && messageForActions.chatKind == ChatKind.TEXT
        val canDelete = isOwnMessage || uiState.isCrewAdmin
        val canCopy = attachment == null && messageForActions.content.isNotBlank()
        val moderationTarget = if (!isOwnMessage && uiState.isCrewAdmin) {
            resolveMemberProfileTarget(
                uiState = uiState,
                senderUserId = messageForActions.userId,
                senderName = messageForActions.senderName,
                senderEmoji = messageForActions.senderEmoji
            )
        } else null

        MessageActionBottomSheet(
            message = messageForActions,
            canCopy = canCopy,
            canEdit = canEdit,
            canDelete = canDelete,
            moderationTarget = moderationTarget,
            isCreatorViewer = uiState.isCrewOwner,
            onDismiss = { heldMessage = null },
            onReply = {
                replyingToMessage = messageForActions
                heldMessage = null
            },
            onTogglePin = {
                viewModel.togglePinMessage(messageForActions)
                heldMessage = null
            },
            onReact = { emoji ->
                viewModel.toggleReaction(messageForActions, emoji)
                heldMessage = null
            },
            onCopy = {
                clipboard.setText(AnnotatedString(messageForActions.content))
                Toast.makeText(context, "Message copied", Toast.LENGTH_SHORT).show()
                heldMessage = null
            },
            onSaveEdit = { updated ->
                viewModel.editChatMessage(messageForActions.id, updated)
                heldMessage = null
            },
            onDelete = {
                viewModel.deleteChatMessage(messageForActions.id)
                heldMessage = null
            },
            onToggleAdminRole = { target, makeAdmin ->
                viewModel.toggleAdminRole(target.targetId, target.displayName, target.isFriendRoster, makeAdmin)
                heldMessage = null
            },
            onKickMember = { target ->
                viewModel.kickMember(target.targetId, target.displayName, target.isFriendRoster)
                heldMessage = null
            },
            onBanMember = { target ->
                viewModel.banMember(target.targetId, target.displayName, target.isFriendRoster)
                heldMessage = null
            }
        )
    }

    val profileToModerate = heldMemberTarget
    if (profileToModerate != null && uiState.isCrewAdmin) {
        MemberProfileActionSheet(
            target = profileToModerate,
            isCreatorViewer = uiState.isCrewOwner,
            onDismiss = { heldMemberTarget = null },
            onToggleAdminRole = { makeAdmin ->
                viewModel.toggleAdminRole(
                    profileToModerate.targetId,
                    profileToModerate.displayName,
                    profileToModerate.isFriendRoster,
                    makeAdmin
                )
            },
            onKickMember = {
                viewModel.kickMember(
                    profileToModerate.targetId,
                    profileToModerate.displayName,
                    profileToModerate.isFriendRoster
                )
            },
            onBanMember = {
                viewModel.banMember(
                    profileToModerate.targetId,
                    profileToModerate.displayName,
                    profileToModerate.isFriendRoster
                )
            }
        )
    }

    val pickerTarget = emojiPickerMessage
    if (pickerTarget != null) {
        ChatEmojiPickerDialog(
            activeReactions = pickerTarget.reactions,
            onSelectEmoji = { emoji ->
                viewModel.toggleReaction(pickerTarget, emoji)
                emojiPickerMessage = null
            },
            onDismiss = { emojiPickerMessage = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrewSwitcherBottomSheet(
    crews: List<CrewDoc>,
    activeCrewId: String?,
    fallbackCrewName: String,
    memberCount: Int,
    onSelectCrew: (String) -> Unit,
    onAddCrewClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = Modifier.testTag("crew_switcher_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Your Crews",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val entries = if (crews.isNotEmpty()) {
                crews.map { Triple(it.id, it.name, "${it.memberUids.size} members") }
            } else {
                listOf(Triple("local", fallbackCrewName, "$memberCount in crew"))
            }

            entries.forEach { (id, name, subtitle) ->
                val active = (crews.isEmpty() && id == "local") || id == activeCrewId
                val initials = name.trim().split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.firstOrNull()?.uppercase().orEmpty() }
                    .ifBlank { "C" }
                Surface(
                    onClick = { if (crews.isNotEmpty()) onSelectCrew(id) else onDismiss() },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        if (active) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active crew",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OutlinedButton(
                onClick = onAddCrewClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crew_switcher_add_button")
            ) {
                Text("Create or Join Crew")
            }
        }
    }
}

@Composable
private fun PendingChatUploadRow(
    pending: PendingChatUpload,
    senderEmoji: String,
    avatarPhotoUri: String?,
    avatarDefaultChoice: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val isFailed = !pending.errorMessage.isNullOrBlank()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isFailed) {
                    Modifier.clickable(onClick = onRetry)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("pending_chat_upload_${pending.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        EmojiAvatar(
            emoji = senderEmoji,
            colorIndex = (pending.senderName.hashCode() and 0x7fffffff) % CrewPalette.size,
            size = 34.dp,
            photoUri = avatarPhotoUri,
            displayName = pending.senderName,
            defaultAvatarChoice = avatarDefaultChoice
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = pending.senderName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isFailed) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.8.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Failed to send",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = if (isFailed) "Failed to send. Tap to retry." else "Sending...",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            if (pending.type == ChatMediaType.IMAGE || pending.type == ChatMediaType.CAMERA) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 260.dp)
                ) {
                    CrewAsyncImage(
                        model = pending.localPreviewUri,
                        contentDescription = pending.label,
                        aspectRatio = 4f / 3f,
                        shape = RoundedCornerShape(10.dp),
                        showRetryText = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        color = if (isFailed) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
                        } else {
                            CrewTheme.tokens.mediaOverlayBg
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!isFailed) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 2.dp,
                                    color = CrewTheme.tokens.whiteOnMedia
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry upload",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = if (isFailed) "Failed to send. Tap to retry." else "Sending...",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isFailed) MaterialTheme.colorScheme.onErrorContainer else CrewTheme.tokens.whiteOnMedia
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFailed) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isFailed) MaterialTheme.colorScheme.error.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.widthIn(max = 280.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isFailed) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Retry upload",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isFailed) "${pending.label} • Failed to send. Tap to retry." else "${pending.label} • Sending...",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isFailed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isFailed) {
                Text(
                    text = pending.errorMessage ?: "Upload failed",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Retry")
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Dismiss")
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingChatMessageRow(
    pending: com.example.data.media.PendingChatMessage,
    senderEmoji: String,
    avatarPhotoUri: String?,
    avatarDefaultChoice: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (pending.isFailed) Modifier.clickable(onClick = onRetry) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("pending_chat_message_${pending.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        EmojiAvatar(
            emoji = senderEmoji,
            colorIndex = (pending.senderName.hashCode() and 0x7fffffff) % CrewPalette.size,
            size = 34.dp,
            photoUri = avatarPhotoUri,
            displayName = pending.senderName,
            defaultAvatarChoice = avatarDefaultChoice
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (pending.isFailed) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (pending.isFailed) MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Text(
                    text = pending.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pending.isFailed) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (pending.isFailed) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Failed to send",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.8.dp
                    )
                }
                Text(
                    text = pending.statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (pending.isFailed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (pending.isFailed) {
                    TextButton(
                        onClick = onRetry,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Retry", fontSize = 11.sp)
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Dismiss", fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun CrewServerRail(
    crews: List<CrewDoc>,
    activeCrewId: String?,
    fallbackCrewName: String,
    onSelectCrew: (String) -> Unit,
    onAddCrewClick: () -> Unit
) {
    val railTokens = CrewTheme.tokens
    Column(
        modifier = Modifier
            .width(56.dp)
            .fillMaxHeight()
            .background(if (railTokens.isSunny) railTokens.cardAlt else MaterialTheme.colorScheme.surfaceContainerLowest)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .testTag("discord_server_rail"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val displayCrews = if (crews.isNotEmpty()) {
            crews.map { Triple(it.id, it.name, it.id == activeCrewId) }
        } else {
            listOf(Triple("local", fallbackCrewName, true))
        }

        displayCrews.forEach { (id, name, active) ->
            val initials = remember(name) {
                name.trim().split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.firstOrNull()?.uppercase().orEmpty() }
                    .ifBlank { "C" }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(enabled = crews.isNotEmpty()) { onSelectCrew(id) },
                contentAlignment = Alignment.Center
            ) {
                if (active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(3.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                            .background(MaterialTheme.colorScheme.onBackground)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(if (active) 14.dp else 22.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.width(28.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        IconButton(
            onClick = onAddCrewClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("server_rail_add_button")
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create or join crew",
                        tint = MintPulse,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCrewSwitchDialog(
    defaultCurrency: String,
    onCreateCrew: (String) -> Unit,
    onJoinCrew: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var crewName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add or Join Crew") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = crewName,
                    onValueChange = { crewName = it },
                    label = { Text("New Crew Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { if (crewName.isNotBlank()) onCreateCrew(crewName.trim()) },
                    enabled = crewName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create Crew ($defaultCurrency)")
                }
                HorizontalDivider()
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.take(180) },
                    label = { Text("Invite code or link") },
                    placeholder = { Text("CREW-XXXXXX or crewpin://join...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { if (inviteCode.isNotBlank()) onJoinCrew(inviteCode.trim()) },
                    enabled = inviteCode.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Join by Code")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun AttachOptionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ChatDateDivider(dateLabel: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("chat_date_divider")
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DiscordMessageRow(
    message: CrewMessageEntity,
    attachment: ChatAttachment?,
    onSwipeReply: () -> Unit,
    isMe: Boolean,
    avatarPhotoUri: String?,
    avatarDefaultChoice: String = "",
    isAdminSender: Boolean,
    showDate: Boolean,
    showReactionPicker: Boolean,
    onToggleReactionPicker: () -> Unit,
    onLongClickMessage: () -> Unit,
    onClickReplyQuote: () -> Unit = {},
    onOpenProfile: (() -> Unit)? = null,
    onLongClickProfile: (() -> Unit)?,
    isVoiceLoading: Boolean,
    isVoiceActive: Boolean,
    voiceProgress: Float,
    voicePositionSec: Int,
    voicePlaybackSpeed: Float = 1.0f,
    voiceErrorMessage: String?,
    seenByNames: List<String> = emptyList(),
    onOpenMap: () -> Unit = {},
    onReact: (String) -> Unit,
    onOpenFullEmojiPicker: () -> Unit,
    onImageClick: (String) -> Unit,
    onFileClick: (ChatAttachment) -> Unit,
    onVoiceToggle: (ChatAttachment) -> Unit,
    onVoiceSeek: (Float) -> Unit = {},
    onVoiceCycleSpeed: () -> Unit = {}
) {
    val tokens = CrewTheme.tokens
    val isEvent = message.chatKind != ChatKind.TEXT
    val eventAccent = when (message.chatKind) {
        ChatKind.HOME_SAFE -> if (tokens.isSunny) tokens.onlineDot else MintPulse
        ChatKind.COME_THROUGH -> if (tokens.isSunny) tokens.primary else ElectricSky
        ChatKind.MEMORY -> if (tokens.isSunny) tokens.liveCoral else SunsetCoral
        ChatKind.JAM -> if (tokens.isSunny) tokens.badgeYellowText else GoldenAmber
        ChatKind.MOVIE -> if (tokens.isSunny) tokens.primary else ElectricSky
        ChatKind.EXPENSE -> if (tokens.isSunny) tokens.badgeYellowText else GoldenAmber
        ChatKind.TEXT -> MaterialTheme.colorScheme.primary
    }
    val baseTimestamp = if (showDate) formatDateTimeCompact(message.createdAtMs) else formatTimeOnly(message.createdAtMs)
    val timestampLabel = if (message.isEdited) "$baseTimestamp (edited)" else baseTimestamp

    if (isEvent) {
        Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .combinedClickable(
                    onClick = { onToggleReactionPicker() },
                    onLongClick = onLongClickMessage
                )
                .padding(horizontal = if (tokens.isSunny) 0.dp else 12.dp, vertical = 4.dp)
                .testTag("chat_message_row_${message.id}"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (message.chatKind == ChatKind.COME_THROUGH) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, eventAccent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_meetup_card_${message.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(eventAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CrewIcon(
                                name = "nav-map",
                                contentDescription = "Meetup",
                                tint = eventAccent,
                                size = 18.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Meetup",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = eventAccent
                            )
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onOpenMap,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("meetup_view_on_map_${message.id}")
                        ) {
                            Text(
                                text = "Map",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = eventAccent
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(eventAccent)
                    )
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.muted,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = baseTimestamp,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted
                    )
                }
            }
            ChatReactionsRow(
                messageId = message.id,
                reactions = message.reactions,
                onToggleReaction = onReact,
                onOpenQuickBar = onToggleReactionPicker
            )
        }
        MessageQuickReactionPopup(
            visible = showReactionPicker,
            messageId = message.id,
            activeReactions = message.reactions,
            onReact = onReact,
            onMoreReactions = onOpenFullEmojiPicker,
            onDismiss = onToggleReactionPicker
        )
        }
        return
    }

    // Sunny theme: exact chat bubble layout matching chat-sunny.png
    if (tokens.isSunny) {
        val bubbleShape = if (isMe) {
            RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
        } else {
            RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
        }
        Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("chat_message_row_${message.id}")
                .combinedClickable(
                    onClick = { onToggleReactionPicker() },
                    onLongClick = onLongClickMessage
                ),
            horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
        ) {
            if (!isMe) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (onOpenProfile != null) {
                            Modifier.clickable(onClick = onOpenProfile)
                        } else Modifier
                    )
                    if (isAdminSender) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.noteYellow.background
                        ) {
                            Text(
                                text = "ADMIN",
                                style = BadgeTextStyle,
                                color = tokens.badgeYellowText,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.muted
                    )
                }
            }

            if (message.hasReply && attachment != null) {
                SunnyQuotedReplyBlock(
                    messageId = message.id,
                    senderName = message.replyToSender.orEmpty(),
                    previewText = message.replyToPreview.orEmpty(),
                    isOnPrimaryBubble = false,
                    onClick = onClickReplyQuote,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }

            SwipeToReplyContainer(
                messageId = message.id,
                onSwipeReply = onSwipeReply
            ) {
            when (attachment?.type) {
                ChatMediaType.IMAGE, ChatMediaType.CAMERA -> {
                    Surface(
                        shape = bubbleShape,
                        color = tokens.card,
                        modifier = Modifier
                            .widthIn(min = 190.dp, max = 230.dp)
                            .crewCardShadow(bubbleShape, tokens)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            CrewAsyncImage(
                                model = attachment.uriString,
                                thumbnailModel = attachment.thumbUriString,
                                useThumbnailForDisplay = !isGifMediaHint(attachment.uriString, attachment.label),
                                contentDescription = attachment.label,
                                contentScale = ContentScale.Crop,
                                aspectRatio = 190f / 110f,
                                shape = RoundedCornerShape(tokens.imageRadius),
                                showRetryText = true,
                                onClickLoaded = { onImageClick(attachment.uriString) },
                                errorTag = "chat_image_error_${message.id}",
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = timestampLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.muted,
                                modifier = Modifier.padding(start = 4.dp, top = 5.dp, bottom = 1.dp)
                            )
                        }
                    }
                }

                ChatMediaType.FILE -> {
                    Surface(
                        shape = bubbleShape,
                        color = if (isMe) tokens.bubbleSelfBg else tokens.bubbleOtherBg,
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .then(if (!isMe) Modifier.crewCardShadow(bubbleShape, tokens) else Modifier)
                            .clip(bubbleShape)
                            .clickable { onFileClick(attachment) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CrewIcon(
                                name = "attach",
                                contentDescription = null,
                                tint = if (isMe) tokens.bubbleSelfText else tokens.accentText,
                                size = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachment.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isMe) tokens.bubbleSelfText else tokens.bubbleOtherText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ChatMediaHelper.formatFileSize(attachment.sizeBytes)} • Tap to open",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMe) tokens.bubbleSelfText.copy(alpha = 0.85f) else tokens.muted
                                )
                            }
                        }
                    }
                }

                ChatMediaType.VOICE -> {
                    val hasVoiceError = !voiceErrorMessage.isNullOrBlank()
                    if (hasVoiceError) {
                        Surface(
                            shape = bubbleShape,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, tokens.liveCoral.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 260.dp)
                                .minimumInteractiveComponentSize()
                                .clip(bubbleShape)
                                .clickable { onVoiceToggle(attachment) }
                                .testTag("voice_error_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CrewIcon(
                                    name = "refresh",
                                    contentDescription = "Retry voice message",
                                    tint = MaterialTheme.colorScheme.error,
                                    size = 18.dp
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Couldn't play. Tap to retry.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    val detail = voiceErrorMessage.orEmpty()
                                    if (detail.isNotBlank() && detail != "Couldn't play. Tap to retry.") {
                                        Text(
                                            text = detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = bubbleShape,
                            color = if (isMe) tokens.bubbleSelfBg else tokens.card,
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 260.dp)
                                .then(if (!isMe) Modifier.crewCardShadow(bubbleShape, tokens) else Modifier)
                                .testTag("voice_message_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onVoiceToggle(attachment) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("voice_toggle_${message.id}")
                                ) {
                                    if (isVoiceLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = if (isMe) tokens.bubbleSelfText else tokens.primary
                                        )
                                    } else {
                                        CrewIcon(
                                            name = if (isVoiceActive) "pause" else "play",
                                            contentDescription = if (isVoiceActive) "Pause voice message" else "Play voice message",
                                            tint = if (isMe) tokens.bubbleSelfText else tokens.primary,
                                            size = 18.dp
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    val barColor = if (isMe) tokens.bubbleSelfText else tokens.primary
                                    val trackColor = if (isMe) tokens.bubbleSelfText.copy(alpha = 0.3f) else tokens.softAccent
                                    if (isVoiceLoading) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = barColor,
                                            trackColor = trackColor
                                        )
                                    } else {
                                        VoiceWaveformBar(
                                            seed = message.id,
                                            progress = if (isVoiceActive) voiceProgress else 0f,
                                            activeColor = barColor,
                                            inactiveColor = trackColor,
                                            interactive = isVoiceActive,
                                            onSeek = onVoiceSeek
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = when {
                                                isVoiceLoading -> "Loading..."
                                                isVoiceActive && attachment.durationSec > 0 ->
                                                    "${ChatMediaHelper.formatDuration(voicePositionSec)} / ${ChatMediaHelper.formatDuration(attachment.durationSec)}"
                                                isVoiceActive -> ChatMediaHelper.formatDuration(voicePositionSec)
                                                else -> ChatMediaHelper.formatDuration(attachment.durationSec)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMe) tokens.bubbleSelfText.copy(alpha = 0.85f) else tokens.muted
                                        )
                                        VoiceSpeedChip(
                                            speed = voicePlaybackSpeed,
                                            tint = barColor,
                                            bgColor = trackColor,
                                            onClick = onVoiceCycleSpeed,
                                            testTag = "voice_speed_${message.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                null -> {
                    Surface(
                        shape = bubbleShape,
                        color = if (isMe) tokens.bubbleSelfBg else tokens.bubbleOtherBg,
                        modifier = Modifier
                            .widthIn(max = 260.dp)
                            .then(if (!isMe) Modifier.crewCardShadow(bubbleShape, tokens) else Modifier)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (message.hasReply) {
                                SunnyQuotedReplyBlock(
                                    messageId = message.id,
                                    senderName = message.replyToSender.orEmpty(),
                                    previewText = message.replyToPreview.orEmpty(),
                                    isOnPrimaryBubble = isMe,
                                    onClick = onClickReplyQuote
                                )
                            }
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isMe) tokens.bubbleSelfText else tokens.bubbleOtherText
                            )
                        }
                    }
                }
            }
            }

            if (message.reactions.isNotEmpty()) {
                ChatReactionsRow(
                    messageId = message.id,
                    reactions = message.reactions,
                    onToggleReaction = onReact,
                    onOpenQuickBar = onToggleReactionPicker
                )
            }
            if (isMe && seenByNames.isNotEmpty()) {
                val seenLabel = when {
                    seenByNames.size == 1 -> "Seen by ${seenByNames.first()}"
                    seenByNames.size == 2 -> "Seen by ${seenByNames[0]} & ${seenByNames[1]}"
                    else -> "Seen by ${seenByNames.first()} +${seenByNames.size - 1}"
                }
                Text(
                    text = seenLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.muted,
                    modifier = Modifier
                        .padding(top = 2.dp, end = 4.dp)
                        .testTag("chat_seen_by_${message.id}")
                )
            }
        }
        MessageQuickReactionPopup(
            visible = showReactionPicker,
            messageId = message.id,
            activeReactions = message.reactions,
            onReact = onReact,
            onMoreReactions = onOpenFullEmojiPicker,
            onDismiss = onToggleReactionPicker
        )
        }
        return
    }

    // Midnight theme: preserve exact existing Discord-style message row
    Box(modifier = Modifier.fillMaxWidth()) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (message.hasReply) {
            MidnightQuotedReplyRow(
                messageId = message.id,
                senderName = message.replyToSender.orEmpty(),
                previewText = message.replyToPreview.orEmpty(),
                onClick = onClickReplyQuote
            )
        }
        Row(
            modifier = Modifier
                .testTag("chat_message_row_${message.id}")
                .fillMaxWidth()
                .combinedClickable(
                    onClick = { onToggleReactionPicker() },
                    onLongClick = onLongClickMessage
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { (onOpenProfile ?: onToggleReactionPicker)() },
                        onLongClick = onLongClickProfile ?: onLongClickMessage
                    ),
                contentAlignment = Alignment.Center
            ) {
                EmojiAvatar(
                    emoji = message.senderEmoji,
                    colorIndex = (message.senderName.hashCode() and 0x7fffffff) % CrewPalette.size,
                    size = 34.dp,
                    photoUri = avatarPhotoUri,
                    userId = message.userId,
                    displayName = message.senderName,
                    defaultAvatarChoice = avatarDefaultChoice
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message.senderName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (onOpenProfile != null) {
                        Modifier.clickable(onClick = onOpenProfile)
                    } else Modifier
                )
                if (isAdminSender) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = tokens.badgeBg
                    ) {
                        Text(
                            text = "ADMIN",
                            style = BadgeTextStyle,
                            color = tokens.badgeText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = timestampLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (message.refLabel.startsWith("NOTE:")) {
                    val cat = message.refLabel.removePrefix("NOTE:").ifBlank { "Note" }
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = noteCategoryAccent(cat)
                    )
                }
            }

            SwipeToReplyContainer(
                messageId = message.id,
                onSwipeReply = onSwipeReply
            ) {
            when (attachment?.type) {
                ChatMediaType.IMAGE, ChatMediaType.CAMERA -> {
                    CrewAsyncImage(
                        model = attachment.uriString,
                        thumbnailModel = attachment.thumbUriString,
                        useThumbnailForDisplay = !isGifMediaHint(attachment.uriString, attachment.label),
                        contentDescription = attachment.label,
                        contentScale = ContentScale.Crop,
                        aspectRatio = 4f / 3f,
                        shape = RoundedCornerShape(10.dp),
                        showRetryText = true,
                        onClickLoaded = { onImageClick(attachment.uriString) },
                        errorTag = "chat_image_error_${message.id}",
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 260.dp)
                    )
                }

                ChatMediaType.FILE -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 280.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onFileClick(attachment) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.InsertDriveFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachment.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ChatMediaHelper.formatFileSize(attachment.sizeBytes)} • Tap to open",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                ChatMediaType.VOICE -> {
                    val hasVoiceError = !voiceErrorMessage.isNullOrBlank()
                    if (hasVoiceError) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 280.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onVoiceToggle(attachment) }
                                .testTag("voice_error_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Retry voice message",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Couldn't play. Tap to retry.",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    val detail = voiceErrorMessage.orEmpty()
                                    if (detail.isNotBlank() && detail != "Couldn't play. Tap to retry.") {
                                        Text(
                                            text = detail,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .widthIn(min = 190.dp, max = 260.dp)
                                .testTag("voice_message_${message.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(end = 10.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onVoiceToggle(attachment) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("voice_toggle_${message.id}")
                                ) {
                                    if (isVoiceLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (isVoiceActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isVoiceActive) "Pause voice message" else "Play voice message",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isVoiceLoading) {
                                        LinearProgressIndicator(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(4.dp)),
                                            color = MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                        )
                                    } else {
                                        VoiceWaveformBar(
                                            seed = message.id,
                                            progress = if (isVoiceActive) voiceProgress else 0f,
                                            activeColor = MaterialTheme.colorScheme.primary,
                                            inactiveColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            interactive = isVoiceActive,
                                            onSeek = onVoiceSeek
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = when {
                                                isVoiceLoading -> "Loading..."
                                                isVoiceActive && attachment.durationSec > 0 ->
                                                    "${ChatMediaHelper.formatDuration(voicePositionSec)} / ${ChatMediaHelper.formatDuration(attachment.durationSec)}"
                                                isVoiceActive -> ChatMediaHelper.formatDuration(voicePositionSec)
                                                else -> ChatMediaHelper.formatDuration(attachment.durationSec)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        VoiceSpeedChip(
                                            speed = voicePlaybackSpeed,
                                            tint = MaterialTheme.colorScheme.primary,
                                            bgColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            onClick = onVoiceCycleSpeed,
                                            testTag = "voice_speed_${message.id}"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                null -> {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            }

            ChatReactionsRow(
                messageId = message.id,
                reactions = message.reactions,
                onToggleReaction = onReact,
                onOpenQuickBar = onToggleReactionPicker
            )
            }
        }
    }
    MessageQuickReactionPopup(
        visible = showReactionPicker,
        messageId = message.id,
        activeReactions = message.reactions,
        onReact = onReact,
        onMoreReactions = onOpenFullEmojiPicker,
        onDismiss = onToggleReactionPicker
    )
    }
}

@Composable
private fun MessageActionBottomSheet(
    message: CrewMessageEntity,
    canCopy: Boolean,
    canEdit: Boolean,
    canDelete: Boolean,
    moderationTarget: MemberProfileTarget?,
    isCreatorViewer: Boolean,
    onDismiss: () -> Unit,
    onReply: () -> Unit,
    onTogglePin: () -> Unit,
    onReact: (String) -> Unit,
    onCopy: () -> Unit,
    onSaveEdit: (String) -> Unit,
    onDelete: () -> Unit,
    onToggleAdminRole: (MemberProfileTarget, Boolean) -> Unit,
    onKickMember: (MemberProfileTarget) -> Unit,
    onBanMember: (MemberProfileTarget) -> Unit
) {
    var confirmBan by remember(message.id) { mutableStateOf(false) }
    var isEditing by remember(message.id) { mutableStateOf(false) }
    var isPickingReaction by remember(message.id) { mutableStateOf(false) }
    var editDraft by remember(message.id, message.content) { mutableStateOf(message.content) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CrewTheme.tokens.overlayScrim)
                .clickable(onClick = onDismiss),
            contentAlignment = if (isEditing || confirmBan) Alignment.Center else Alignment.BottomCenter
        ) {
            if (isEditing) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 520.dp)
                        .clickable(enabled = false) {}
                        .testTag("edit_message_dialog")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Edit Message",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = editDraft,
                            onValueChange = { editDraft = it },
                            label = { Text("Message") },
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_message_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = onDismiss) {
                                Text("Cancel")
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onSaveEdit(editDraft) },
                                enabled = editDraft.isNotBlank() && editDraft.trim() != message.content.trim(),
                                modifier = Modifier.testTag("edit_message_save_button")
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            } else if (confirmBan && moderationTarget != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 480.dp)
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Ban ${moderationTarget.displayName}?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${moderationTarget.displayName} will be removed and blocked from rejoining until unbanned.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { confirmBan = false }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { onBanMember(moderationTarget) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Ban")
                            }
                        }
                    }
                }
            } else if (isPickingReaction) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = 460.dp)
                        .clickable(enabled = false) {}
                        .testTag("message_action_emoji_picker")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 14.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(onClick = { isPickingReaction = false }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to actions")
                            }
                            Text(
                                text = "React with Emoji",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CREW_REACTION_SECTIONS.forEach { (sectionTitle, emojis) ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = sectionTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        emojis.forEach { emoji ->
                                            val active = emoji in message.reactions
                                            Surface(
                                                onClick = { onReact(emoji) },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (active) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                },
                                                border = BorderStroke(
                                                    width = if (active) 1.25.dp else 1.dp,
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                ),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("message_action_picker_emoji_$emoji")
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(text = emoji, fontSize = 20.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .clickable(enabled = false) {}
                        .testTag("message_action_sheet")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${message.senderName} • ${formatTimeOnly(message.createdAtMs)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (message.content.isNotBlank()) {
                            Text(
                                text = message.content,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Quick emoji reactions + more reactions button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QUICK_CHAT_REACTIONS.forEach { emoji ->
                                val active = emoji in message.reactions
                                Surface(
                                    onClick = { onReact(emoji) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("message_action_react_$emoji")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(text = emoji, fontSize = 18.sp)
                                    }
                                }
                            }
                            Surface(
                                onClick = { isPickingReaction = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("message_action_more_reactions")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddReaction,
                                        contentDescription = "More emoji reactions",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        SheetActionRow(
                            crewIconName = "reply",
                            label = "Reply",
                            testTag = "message_action_reply",
                            onClick = onReply
                        )

                        if (!message.refLabel.startsWith("STATUS:") && !message.refLabel.startsWith("NOTE:")) {
                            SheetActionRow(
                                crewIconName = "pin-message",
                                label = if (message.pinned) "Unpin" else "Pin message",
                                testTag = "message_action_pin",
                                onClick = onTogglePin
                            )
                        }

                        if (canCopy) {
                            SheetActionRow(
                                icon = Icons.Default.ContentCopy,
                                label = "Copy Text",
                                testTag = "message_action_copy",
                                onClick = onCopy
                            )
                        }

                        if (canEdit) {
                            SheetActionRow(
                                icon = Icons.Default.Edit,
                                label = "Edit Message",
                                testTag = "message_action_edit",
                                onClick = { isEditing = true }
                            )
                        }

                        if (canDelete) {
                            SheetActionRow(
                                icon = Icons.Default.DeleteOutline,
                                label = "Delete Message",
                                tint = MaterialTheme.colorScheme.error,
                                testTag = "message_action_delete",
                                onClick = onDelete
                            )
                        }

                        if (moderationTarget != null && !moderationTarget.isOwner && (isCreatorViewer || !moderationTarget.isAdmin)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Moderation",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            if (isCreatorViewer) {
                                SheetActionRow(
                                    icon = Icons.Default.Shield,
                                    label = if (moderationTarget.isAdmin) "Remove Admin from ${moderationTarget.displayName}" else "Make ${moderationTarget.displayName} Admin",
                                    tint = if (moderationTarget.isAdmin) MaterialTheme.colorScheme.onSurface else ElectricSky,
                                    testTag = "message_action_toggle_admin",
                                    onClick = { onToggleAdminRole(moderationTarget, !moderationTarget.isAdmin) }
                                )
                            }
                            SheetActionRow(
                                icon = Icons.Default.PersonRemove,
                                label = "Kick ${moderationTarget.displayName}",
                                testTag = "message_action_kick",
                                onClick = { onKickMember(moderationTarget) }
                            )
                            SheetActionRow(
                                icon = Icons.Default.Block,
                                label = "Ban ${moderationTarget.displayName}",
                                tint = MaterialTheme.colorScheme.error,
                                testTag = "message_action_ban",
                                onClick = { confirmBan = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceWaveformBar(
    seed: String,
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    interactive: Boolean,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val bars = remember(seed) {
        val count = 20
        val base = seed.hashCode()
        List(count) { idx ->
            val v = kotlin.math.abs((base * 31 + idx * 97) % 100)
            0.28f + (v / 100f) * 0.72f
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .pointerInput(interactive) {
                if (interactive) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            onSeek((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        bars.forEachIndexed { idx, amp ->
            val barFraction = (idx + 0.5f) / bars.size.toFloat()
            val played = progress > 0f && barFraction <= progress
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height((amp * 22f).dp.coerceAtLeast(4.dp))
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (played) activeColor else inactiveColor)
            )
        }
    }
}

@Composable
private fun VoiceSpeedChip(
    speed: Float,
    tint: Color,
    bgColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val label = when (speed) {
        1.5f -> "1.5x"
        2.0f -> "2x"
        else -> "1x"
    }
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = bgColor
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}
