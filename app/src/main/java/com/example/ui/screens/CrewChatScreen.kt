package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddReaction
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.ChatKind
import com.example.data.local.CrewDoc
import com.example.data.local.CrewMessageEntity
import com.example.data.media.ChatAttachment
import com.example.data.media.ChatMediaHelper
import com.example.data.media.ChatMediaType
import com.example.data.media.VoiceMessagePlayer
import com.example.data.media.VoiceMessageRecorder
import com.example.data.media.parseChatAttachment
import com.example.ui.CrewPinUiState
import com.example.ui.CrewPinViewModel
import com.example.ui.CrewShareHelper
import com.example.ui.theme.CrewPalette
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SunsetCoral
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private val QUICK_REACTIONS = listOf("❤️", "😂", "🔥", "👍")
private val STARTER_CHIPS = listOf(
    "Who's free?",
    "Drop a song",
    "On my way",
    "Home safe"
)

@Composable
private fun chatBackgroundTint(preset: Int): Color = when (preset) {
    1 -> Color(0xFF1F332B).copy(alpha = 0.22f)
    2 -> Color(0xFF1D2939).copy(alpha = 0.24f)
    3 -> Color(0xFF332D22).copy(alpha = 0.22f)
    4 -> Color(0xFF362421).copy(alpha = 0.22f)
    5 -> Color(0xFF35212B).copy(alpha = 0.22f)
    else -> Color.Transparent
}

@Composable
fun CrewChatScreen(
    uiState: CrewPinUiState,
    viewModel: CrewPinViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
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

    val voiceRecorder = remember(context) { VoiceMessageRecorder(context.applicationContext) }
    val voicePlayer = remember { VoiceMessagePlayer() }
    val isRecording by voiceRecorder.isRecording.collectAsStateWithLifecycle()
    val playingVoiceUri by voicePlayer.activeUri.collectAsStateWithLifecycle()
    val isVoicePlaying by voicePlayer.isPlaying.collectAsStateWithLifecycle()
    val voiceProgress by voicePlayer.progress.collectAsStateWithLifecycle()
    val voicePositionSec by voicePlayer.positionSec.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()
    val shownMessages = uiState.visibleChatMessages

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancelAndDelete()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (true) {
                delay(1000L)
                recordingSeconds += 1
            }
        }
    }

    LaunchedEffect(shownMessages.size) {
        if (shownMessages.isNotEmpty()) {
            listState.animateScrollToItem(shownMessages.lastIndex)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                ChatMediaHelper.copyUriToInternalMedia(context, uri, "img", "jpg")
                    .onSuccess { copied ->
                        viewModel.sendChatMedia(
                            type = ChatMediaType.IMAGE,
                            label = copied.displayName,
                            uriString = copied.internalUriString,
                            senderName = activeSender,
                            sizeBytes = copied.sizeBytes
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
                ChatMediaHelper.copyUriToInternalMedia(context, uri, "file", "bin")
                    .onSuccess { copied ->
                        viewModel.sendChatMedia(
                            type = ChatMediaType.FILE,
                            label = copied.displayName,
                            uriString = copied.internalUriString,
                            senderName = activeSender,
                            sizeBytes = copied.sizeBytes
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
            viewModel.sendChatMedia(
                type = ChatMediaType.CAMERA,
                label = "Camera Photo",
                uriString = Uri.fromFile(file).toString(),
                senderName = activeSender,
                sizeBytes = file.length()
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
            .onFailure {
                Toast.makeText(context, "Could not start voice recording", Toast.LENGTH_SHORT).show()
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
                // Compact sub-bar with crew switcher chip on phones (no left rail crowding chat)
                Surface(color = MaterialTheme.colorScheme.background) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!showSideRail) {
                            val activeName = uiState.activeCrew?.name ?: uiState.settings.crewName
                            val crewInitials = remember(activeName) {
                                activeName.trim().split(" ")
                                    .filter { it.isNotBlank() }
                                    .take(2)
                                    .joinToString("") { it.first().uppercase() }
                                    .ifBlank { "C" }
                            }
                            Surface(
                                onClick = { showCrewSwitcherSheet = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("crew_switcher_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = crewInitials,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Switch crew",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "# general • ${uiState.memberNames.size} online",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .clickable { showNoteDialog = true }
                            .testTag("chat_post_note_chip")
                    ) {
                        Text(
                            text = "New Note",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val recent = shownMessages.takeLast(10)
                                .joinToString("\n") { "${it.senderEmoji} ${it.senderName}: ${it.content}" }
                                .ifBlank { "Join ${uiState.settings.crewName} on CrewPin!" }
                            CrewShareHelper.shareText(context, "${uiState.settings.crewName} Recap", recent)
                        },
                        modifier = Modifier.testTag("chat_share_recap_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share chat recap", modifier = Modifier.size(19.dp))
                    }
                }
            }

            ActiveStatusRowBar(
                presences = uiState.memberPresences,
                myName = uiState.settings.myName,
                onUpdateMyStatus = { showStatusDialog = true },
                onReplyToFriendNote = { friendName, reply ->
                    viewModel.sendChat("Replied to $friendName's note: $reply", activeSender)
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

            if (shownMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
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
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_lazy_column"),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(shownMessages, key = { _, msg -> msg.id }) { index, msg ->
                        val showDateDivider = index == 0 ||
                            !isSameCalendarDay(shownMessages[index - 1].createdAtMs, msg.createdAtMs)
                        val attachment = remember(msg.refLabel, msg.content) { parseChatAttachment(msg) }
                        val isMe = msg.senderName == uiState.settings.myName
                        val isAdminSender = msg.userId == uiState.activeCrew?.ownerId ||
                            uiState.activeCrew?.adminUids?.contains(msg.userId) == true ||
                            uiState.friends.any {
                                it.name == msg.senderName &&
                                    uiState.activeCrew?.adminUids?.contains("LOCAL_ADMIN:${it.id}") == true
                            }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            if (showDateDivider) {
                                ChatDateDivider(dateLabel = formatDateFull(msg.createdAtMs))
                            }
                            DiscordMessageRow(
                                message = msg,
                                attachment = attachment,
                                avatarPhotoUri = if (isMe) uiState.settings.profilePhotoUri else null,
                                isAdminSender = isAdminSender,
                                showReactionPicker = expandedReactionMsgId == msg.id,
                                onToggleReactionPicker = {
                                    expandedReactionMsgId = if (expandedReactionMsgId == msg.id) null else msg.id
                                },
                                isVoiceActive = attachment != null && playingVoiceUri == attachment.uriString && isVoicePlaying,
                                voiceProgress = if (attachment != null && playingVoiceUri == attachment.uriString) voiceProgress else 0f,
                                voicePositionSec = if (attachment != null && playingVoiceUri == attachment.uriString) voicePositionSec else 0,
                                onReact = { emoji ->
                                    viewModel.toggleReaction(msg, emoji)
                                    expandedReactionMsgId = null
                                },
                                onImageClick = { uri -> lightboxImageUri = uri },
                                onFileClick = { fileAtt ->
                                    if (!ChatMediaHelper.openFile(context, fileAtt.uriString, fileAtt.label)) {
                                        Toast.makeText(context, "No app found to open this file", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onVoiceToggle = { voiceAtt ->
                                    voicePlayer.toggle(context, voiceAtt.uriString, scope)
                                }
                            )
                        }
                    }
                }
            }

            // Compact Discord-style Composer & Media Strip
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 1.dp) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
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
                                onClick = { voiceRecorder.cancelAndDelete() },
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
                                text = "Recording ${ChatMediaHelper.formatDuration(recordingSeconds)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            FilledIconButton(
                                onClick = {
                                    val saved = voiceRecorder.stopAndSave()
                                    if (saved != null) {
                                        viewModel.sendChatMedia(
                                            type = ChatMediaType.VOICE,
                                            label = "Voice Message",
                                            uriString = saved.first,
                                            senderName = activeSender,
                                            durationSec = saved.second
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
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { showAttachStrip = !showAttachStrip },
                                modifier = Modifier.testTag("chat_attach_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showAttachStrip) Icons.Default.Close else Icons.Default.AttachFile,
                                    contentDescription = if (showAttachStrip) "Hide attachments" else "Attach photo, camera, file, or voice"
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                        launchCamera()
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.testTag("chat_quick_camera")
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = "Open camera")
                            }
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text("Message #general", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                maxLines = 4,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crew_chat_input")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            if (draft.isBlank()) {
                                FilledIconButton(
                                    onClick = {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                            startVoiceRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    modifier = Modifier.testTag("chat_quick_mic")
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = "Record voice message")
                                }
                            } else {
                                FilledIconButton(
                                    onClick = {
                                        val text = draft
                                        draft = ""
                                        viewModel.sendChat(text, activeSender)
                                    },
                                    modifier = Modifier.testTag("crew_chat_send")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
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
                    .background(Color.Black)
                    .clickable { lightboxImageUri = null }
            ) {
                AsyncImage(
                    model = lightboxImageUri,
                    contentDescription = "Full screen image preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { lightboxImageUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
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
            onDismiss = { showStatusDialog = false },
            onShareNote = { text, _, _, status ->
                viewModel.updatePresenceStatus(status, text)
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
            onDismiss = { showNoteDialog = false },
            onShareNote = { text, category, author, status ->
                viewModel.updatePresenceStatus(status, text)
                viewModel.postCrewNote(category, text, author)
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
                    .joinToString("") { it.first().uppercase() }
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
private fun CrewServerRail(
    crews: List<CrewDoc>,
    activeCrewId: String?,
    fallbackCrewName: String,
    onSelectCrew: (String) -> Unit,
    onAddCrewClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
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
                    .joinToString("") { it.first().uppercase() }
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
                    onValueChange = { inviteCode = it.uppercase() },
                    label = { Text("Invite Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { if (inviteCode.isNotBlank()) onJoinCrew(inviteCode.trim()) },
                    enabled = inviteCode.isNotBlank(),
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

@Composable
private fun DiscordMessageRow(
    message: CrewMessageEntity,
    attachment: ChatAttachment?,
    avatarPhotoUri: String?,
    isAdminSender: Boolean,
    showReactionPicker: Boolean,
    onToggleReactionPicker: () -> Unit,
    isVoiceActive: Boolean,
    voiceProgress: Float,
    voicePositionSec: Int,
    onReact: (String) -> Unit,
    onImageClick: (String) -> Unit,
    onFileClick: (ChatAttachment) -> Unit,
    onVoiceToggle: (ChatAttachment) -> Unit
) {
    val isEvent = message.chatKind != ChatKind.TEXT
    val eventAccent = when (message.chatKind) {
        ChatKind.HOME_SAFE -> MintPulse
        ChatKind.COME_THROUGH -> ElectricSky
        ChatKind.MEMORY -> SunsetCoral
        ChatKind.JAM -> GoldenAmber
        ChatKind.MOVIE -> ElectricSky
        ChatKind.EXPENSE -> GoldenAmber
        ChatKind.TEXT -> MaterialTheme.colorScheme.primary
    }

    if (isEvent) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = formatTimeOnly(message.createdAtMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
        return
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleReactionPicker() }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        EmojiAvatar(
            emoji = message.senderEmoji,
            colorIndex = (message.senderName.hashCode() and 0x7fffffff) % CrewPalette.size,
            size = 34.dp,
            photoUri = avatarPhotoUri
        )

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
                    overflow = TextOverflow.Ellipsis
                )
                if (isAdminSender) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = GoldenAmber.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = "ADMIN",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = GoldenAmber,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = formatDateTimeCompact(message.createdAtMs),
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

            when (attachment?.type) {
                ChatMediaType.IMAGE, ChatMediaType.CAMERA -> {
                    AsyncImage(
                        model = attachment.uriString,
                        contentDescription = attachment.label,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 260.dp)
                            .heightIn(min = 120.dp, max = 230.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onImageClick(attachment.uriString) }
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.widthIn(min = 180.dp, max = 260.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(end = 10.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { onVoiceToggle(attachment) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isVoiceActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isVoiceActive) "Pause voice message" else "Play voice message",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { if (isVoiceActive) voiceProgress else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                                Text(
                                    text = if (isVoiceActive) {
                                        ChatMediaHelper.formatDuration(voicePositionSec)
                                    } else {
                                        ChatMediaHelper.formatDuration(attachment.durationSec)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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

            if (message.reactions.isNotEmpty() || showReactionPicker) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    val toShow = if (showReactionPicker) QUICK_REACTIONS else message.reactions
                    toShow.forEach { emoji ->
                        val active = emoji in message.reactions
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onReact(emoji) }
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (!showReactionPicker) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable { onToggleReactionPicker() }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddReaction,
                                contentDescription = "Add reaction",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
