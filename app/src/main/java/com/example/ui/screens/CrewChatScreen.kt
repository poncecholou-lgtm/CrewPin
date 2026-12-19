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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
    var lightboxImageUri by remember { mutableStateOf<String?>(null) }
    var showAttachStrip by remember { mutableStateOf(false) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgTint),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 740.dp)
        ) {
            // Flat Spotify-simple header
            Surface(color = MaterialTheme.colorScheme.background) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${uiState.memberNames.size} in crew • Photos, files & voice",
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
                            text = "+ Note",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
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
                        Icon(Icons.Default.Share, contentDescription = "Share chat recap")
                    }
                }
            }

            ActiveStatusRowBar(
                presences = uiState.memberPresences,
                myName = uiState.settings.myName,
                onUpdateMyStatus = { showStatusDialog = true },
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            ) {}

            if (shownMessages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Start the conversation", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Send a message, photo, camera snap, file, or voice note to your crew.",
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
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shownMessages, key = { it.id }) { msg ->
                        val attachment = remember(msg.refLabel, msg.content) { parseChatAttachment(msg) }
                        CrewMessageBubble(
                            message = msg,
                            attachment = attachment,
                            isMe = msg.senderName == uiState.settings.myName,
                            isVoiceActive = attachment != null && playingVoiceUri == attachment.uriString && isVoicePlaying,
                            voiceProgress = if (attachment != null && playingVoiceUri == attachment.uriString) voiceProgress else 0f,
                            voicePositionSec = if (attachment != null && playingVoiceUri == attachment.uriString) voicePositionSec else 0,
                            onReact = { emoji -> viewModel.toggleReaction(msg, emoji) },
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

            // Composer & Media Strip
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, tonalElevation = 2.dp) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    AnimatedVisibility(visible = showAttachStrip && !isRecording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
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
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                                placeholder = { Text("Message…", maxLines = 1) },
                                maxLines = 4,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("crew_chat_input")
                            )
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
        UpdateStatusDialog(
            currentStatus = uiState.settings.presenceStatus,
            currentThought = uiState.settings.noteBubble,
            onDismiss = { showStatusDialog = false },
            onSave = { status, thought ->
                viewModel.updatePresenceStatus(status, thought)
                showStatusDialog = false
            }
        )
    }

    if (showNoteDialog) {
        PostNoteRantDialog(
            members = uiState.memberNames,
            defaultAuthor = activeSender,
            onDismiss = { showNoteDialog = false },
            onPost = { category, content, author ->
                viewModel.postCrewNote(category, content, author)
                showNoteDialog = false
            }
        )
    }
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
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CrewMessageBubble(
    message: CrewMessageEntity,
    attachment: ChatAttachment?,
    isMe: Boolean,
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

    val bubbleBg = if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val bubbleFg = if (isMe) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isEvent) Alignment.CenterHorizontally else if (isMe) Alignment.End else Alignment.Start
    ) {
        if (isEvent) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, eventAccent.copy(alpha = 0.35f)),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(message.senderEmoji, fontSize = 16.sp)
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        if (message.refLabel.isNotBlank()) {
                            Text(
                                text = message.refLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = eventAccent
                            )
                        }
                        Text(message.content, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (isMe) 18.dp else 4.dp,
                            bottomEnd = if (isMe) 4.dp else 18.dp
                        )
                    )
                    .background(bubbleBg)
                    .padding(horizontal = if (attachment?.type == ChatMediaType.IMAGE || attachment?.type == ChatMediaType.CAMERA) 6.dp else 12.dp, vertical = if (attachment?.type == ChatMediaType.IMAGE || attachment?.type == ChatMediaType.CAMERA) 6.dp else 9.dp)
            ) {
                if (!isMe) {
                    Text(
                        text = "${message.senderEmoji} ${message.senderName}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = if (attachment?.type == ChatMediaType.IMAGE || attachment?.type == ChatMediaType.CAMERA) 6.dp else 0.dp)
                    )
                }

                when (attachment?.type) {
                    ChatMediaType.IMAGE, ChatMediaType.CAMERA -> {
                        AsyncImage(
                            model = attachment.uriString,
                            contentDescription = attachment.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 260.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onImageClick(attachment.uriString) }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatTimeOnly(message.createdAtMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = bubbleFg.copy(alpha = 0.72f),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }

                    ChatMediaType.FILE -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onFileClick(attachment) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bubbleFg.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.InsertDriveFile, contentDescription = null, tint = bubbleFg, modifier = Modifier.size(20.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = attachment.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = bubbleFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ChatMediaHelper.formatFileSize(attachment.sizeBytes)} • Tap to open",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = bubbleFg.copy(alpha = 0.75f)
                                )
                            }
                        }
                        Text(
                            text = formatTimeOnly(message.createdAtMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = bubbleFg.copy(alpha = 0.72f)
                        )
                    }

                    ChatMediaType.VOICE -> {
                        Row(
                            modifier = Modifier.widthIn(min = 180.dp, max = 250.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = { onVoiceToggle(attachment) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = bubbleFg.copy(alpha = 0.18f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isVoiceActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = if (isVoiceActive) "Pause voice message" else "Play voice message",
                                            tint = bubbleFg
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { if (isVoiceActive) voiceProgress else 0f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = bubbleFg,
                                    trackColor = bubbleFg.copy(alpha = 0.25f)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isVoiceActive) {
                                            ChatMediaHelper.formatDuration(voicePositionSec)
                                        } else {
                                            ChatMediaHelper.formatDuration(attachment.durationSec)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bubbleFg.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatTimeOnly(message.createdAtMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = bubbleFg.copy(alpha = 0.72f)
                                    )
                                }
                            }
                        }
                    }

                    null -> {
                        if (message.refLabel.startsWith("NOTE:")) {
                            val cat = message.refLabel.removePrefix("NOTE:").ifBlank { "Life" }
                            Spacer(modifier = Modifier.height(2.dp))
                            TagPill(
                                text = noteCategoryDisplay(cat),
                                accent = if (isMe) MaterialTheme.colorScheme.onPrimary else noteCategoryAccent(cat)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyMedium,
                            color = bubbleFg
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatTimeOnly(message.createdAtMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = bubbleFg.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Compact emoji reaction bar
        Row(
            modifier = Modifier.padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            QUICK_REACTIONS.forEach { emoji ->
                val active = emoji in message.reactions
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                        .clickable { onReact(emoji) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(emoji, fontSize = if (active) 13.sp else 11.sp)
                }
            }
        }
    }
}
