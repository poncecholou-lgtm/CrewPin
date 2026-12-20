package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.Build
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TagFaces
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.local.InsideJokeEntity
import com.example.data.media.ChatMediaHelper
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SunsetCoral
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class MemeMediaKind { PLAIN, STICKER, PHOTO, GIF }

data class ParsedMeme(
    val kind: MemeMediaKind,
    val mediaValue: String,
    val stickerTag: String,
    val caption: String
)

private const val STICKER_PREFIX = "[MEME_STICKER:"
private const val PHOTO_PREFIX = "[MEME_PHOTO:"
private const val GIF_PREFIX = "[MEME_GIF:"

data class MemeStickerOption(
    val emoji: String,
    val tag: String,
    val accent: Color
)

val MEME_STICKER_PACK = listOf(
    MemeStickerOption("💀", "BRO??", SunsetCoral),
    MemeStickerOption("😭", "I'M DEAD", ElectricSky),
    MemeStickerOption("🔥", "COOKED", GoldenAmber),
    MemeStickerOption("🤡", "NAHH", SoftRose),
    MemeStickerOption("👑", "BIG W", MintPulse),
    MemeStickerOption("🫡", "REAL", LavenderPop),
    MemeStickerOption("🫠", "SEND HELP", SunsetCoral),
    MemeStickerOption("🍜", "HUNGRY", GoldenAmber),
    MemeStickerOption("👀", "CAUGHT", DiscordBlurple),
    MemeStickerOption("🫶", "SO REAL", SoftRose),
    MemeStickerOption("⚡", "LOCK IN", ElectricSky),
    MemeStickerOption("☕", "NEED COFFEE", MintPulse)
)

fun encodeMemeBackstory(
    kind: MemeMediaKind,
    mediaValue: String,
    stickerTag: String,
    caption: String
): String {
    val cleanCaption = caption.trim()
    val cleanMedia = mediaValue.trim()
    return when (kind) {
        MemeMediaKind.STICKER -> if (cleanMedia.isNotBlank()) {
            "$STICKER_PREFIX$cleanMedia|${stickerTag.trim()}|$cleanCaption]"
        } else cleanCaption

        MemeMediaKind.PHOTO -> if (cleanMedia.isNotBlank()) {
            "$PHOTO_PREFIX$cleanMedia|$cleanCaption]"
        } else cleanCaption

        MemeMediaKind.GIF -> if (cleanMedia.isNotBlank()) {
            "$GIF_PREFIX$cleanMedia|$cleanCaption]"
        } else cleanCaption

        MemeMediaKind.PLAIN -> cleanCaption
    }
}

fun parseMemeBackstory(raw: String): ParsedMeme {
    val trimmed = raw.trim()
    return when {
        trimmed.startsWith(STICKER_PREFIX) && trimmed.endsWith("]") -> {
            val body = trimmed.removePrefix(STICKER_PREFIX).removeSuffix("]")
            val parts = body.split("|", limit = 3)
            ParsedMeme(
                kind = MemeMediaKind.STICKER,
                mediaValue = parts.getOrElse(0) { "💀" },
                stickerTag = parts.getOrElse(1) { "MEME" },
                caption = parts.getOrElse(2) { "" }
            )
        }

        trimmed.startsWith(PHOTO_PREFIX) && trimmed.endsWith("]") -> {
            val body = trimmed.removePrefix(PHOTO_PREFIX).removeSuffix("]")
            val parts = body.split("|", limit = 2)
            ParsedMeme(
                kind = MemeMediaKind.PHOTO,
                mediaValue = parts.getOrElse(0) { "" },
                stickerTag = "PHOTO",
                caption = parts.getOrElse(1) { "" }
            )
        }

        trimmed.startsWith(GIF_PREFIX) && trimmed.endsWith("]") -> {
            val body = trimmed.removePrefix(GIF_PREFIX).removeSuffix("]")
            val parts = body.split("|", limit = 2)
            ParsedMeme(
                kind = MemeMediaKind.GIF,
                mediaValue = parts.getOrElse(0) { "" },
                stickerTag = "GIF",
                caption = parts.getOrElse(1) { "" }
            )
        }

        else -> ParsedMeme(
            kind = MemeMediaKind.PLAIN,
            mediaValue = "",
            stickerTag = "",
            caption = trimmed
        )
    }
}

@Composable
fun MemeCard(
    meme: InsideJokeEntity,
    onPlusOne: () -> Unit,
    onOpenAuthor: (() -> Unit)? = null,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val parsed = remember(meme.backstory) { parseMemeBackstory(meme.backstory) }
    var previewMediaUri by remember { mutableStateOf<String?>(null) }

    val badgeText = when (parsed.kind) {
        MemeMediaKind.STICKER -> "STICKER"
        MemeMediaKind.PHOTO -> "PHOTO"
        MemeMediaKind.GIF -> "GIF"
        MemeMediaKind.PLAIN -> "MEME"
    }
    val badgeAccent = when (parsed.kind) {
        MemeMediaKind.STICKER -> SoftRose
        MemeMediaKind.PHOTO -> ElectricSky
        MemeMediaKind.GIF -> LavenderPop
        MemeMediaKind.PLAIN -> GoldenAmber
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meme_card_${meme.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = meme.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TagPill(text = badgeText, accent = badgeAccent)
                TagPill(text = "${meme.useCount}x", accent = GoldenAmber)
            }

            when (parsed.kind) {
                MemeMediaKind.STICKER -> {
                    val accent = MEME_STICKER_PACK.firstOrNull { it.emoji == parsed.mediaValue }?.accent ?: SoftRose
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = accent.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(text = parsed.mediaValue, fontSize = 44.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                if (parsed.stickerTag.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = accent
                                    ) {
                                        Text(
                                            text = parsed.stickerTag.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                if (parsed.caption.isNotBlank()) {
                                    Text(
                                        text = parsed.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                MemeMediaKind.PHOTO, MemeMediaKind.GIF -> {
                    if (parsed.mediaValue.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 280.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable { previewMediaUri = parsed.mediaValue }
                        ) {
                            MemeMediaImage(
                                uriString = parsed.mediaValue,
                                isGif = parsed.kind == MemeMediaKind.GIF || parsed.mediaValue.lowercase().contains(".gif"),
                                contentDescription = meme.title,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (parsed.kind == MemeMediaKind.GIF) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Black.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "GIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (parsed.caption.isNotBlank()) {
                        Text(
                            text = parsed.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                MemeMediaKind.PLAIN -> {
                    if (parsed.caption.isNotBlank()) {
                        Text(
                            text = parsed.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onPlusOne,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text("+1 Laugh", maxLines = 1)
                    }
                    if (meme.startedBy.isNotBlank()) {
                        Text(
                            text = "by ${meme.startedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = if (onOpenAuthor != null) {
                                Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable(onClick = onOpenAuthor)
                                    .padding(horizontal = 4.dp, vertical = 8.dp)
                            } else Modifier
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share meme",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete meme",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }

    val fullUri = previewMediaUri
    if (fullUri != null) {
        Dialog(
            onDismissRequest = { previewMediaUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { previewMediaUri = null },
                contentAlignment = Alignment.Center
            ) {
                MemeMediaImage(
                    uriString = fullUri,
                    isGif = parsed.kind == MemeMediaKind.GIF || fullUri.lowercase().contains(".gif"),
                    contentDescription = meme.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                )
                IconButton(
                    onClick = { previewMediaUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                }
            }
        }
    }
}

/**
 * Renders photos via Coil AsyncImage and animates local GIF files natively on Android 9+
 * using ImageDecoder + AnimatedImageDrawable without requiring extra Gradle dependencies.
 */
@Composable
fun MemeMediaImage(
    uriString: String,
    isGif: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val isLocalFile = uriString.startsWith("file://") || uriString.startsWith("content://")
    var decodedDrawable by remember(uriString, isGif) { mutableStateOf<AnimatedImageDrawable?>(null) }

    if (isGif && isLocalFile && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        LaunchedEffect(uriString) {
            val drawable = withContext(Dispatchers.IO) {
                runCatching {
                    val uri = Uri.parse(uriString)
                    val source = if (uri.scheme == "file" && uri.path != null) {
                        ImageDecoder.createSource(File(uri.path!!))
                    } else {
                        ImageDecoder.createSource(context.contentResolver, uri)
                    }
                    ImageDecoder.decodeDrawable(source) as? AnimatedImageDrawable
                }.getOrNull()
            }
            decodedDrawable = drawable
        }
    }

    val anim = decodedDrawable
    if (anim != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = if (contentScale == ContentScale.Fit) {
                        ImageView.ScaleType.FIT_CENTER
                    } else {
                        ImageView.ScaleType.CENTER_CROP
                    }
                    this.contentDescription = contentDescription
                }
            },
            update = { view ->
                view.setImageDrawable(anim)
                anim.start()
            },
            modifier = modifier
        )
    } else {
        AsyncImage(
            model = uriString,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMemeDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: (title: String, encodedBackstory: String, startedBy: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var modeIndex by remember { mutableIntStateOf(0) } // 0 = Sticker, 1 = Photo, 2 = GIF
    var title by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var startedBy by remember(members) { mutableStateOf(members.firstOrNull() ?: "Crew") }
    var selectedSticker by remember { mutableStateOf(MEME_STICKER_PACK.first()) }
    var pickedMediaUri by remember { mutableStateOf<String?>(null) }
    var gifUrlInput by remember { mutableStateOf("") }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val isGifMime = context.contentResolver.getType(uri)?.contains("gif", ignoreCase = true) == true
                val copied = ChatMediaHelper.copyUriToInternalMedia(
                    context = context,
                    sourceUri = uri,
                    prefix = "meme",
                    fallbackExt = if (isGifMime) "gif" else "jpg"
                )
                val targetUri = copied.getOrNull()?.internalUriString ?: uri.toString()
                pickedMediaUri = targetUri
                if (isGifMime) modeIndex = 2
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        pendingCameraFile = null
        if (success && file != null && file.exists() && file.length() > 0L) {
            pickedMediaUri = Uri.fromFile(file).toString()
            modeIndex = 1
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runCatching {
                val (file, uri) = ChatMediaHelper.createCameraCaptureTarget(context)
                pendingCameraFile = file
                cameraLauncher.launch(uri)
            }.onFailure {
                Toast.makeText(context, "Unable to open camera", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Camera permission is needed to snap a meme", Toast.LENGTH_SHORT).show()
        }
    }

    val activeKind = when (modeIndex) {
        0 -> MemeMediaKind.STICKER
        1 -> if (pickedMediaUri != null) MemeMediaKind.PHOTO else MemeMediaKind.PLAIN
        else -> if (pickedMediaUri != null || gifUrlInput.isNotBlank()) MemeMediaKind.GIF else MemeMediaKind.PLAIN
    }

    val canSave = title.isNotBlank() && when (modeIndex) {
        0 -> true
        1 -> pickedMediaUri != null || caption.isNotBlank()
        else -> pickedMediaUri != null || gifUrlInput.isNotBlank() || caption.isNotBlank()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .testTag("add_meme_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Drop a Meme",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Clean aligned mode selector: Sticker / Photo / GIF
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple(0, "Sticker", Icons.Default.TagFaces),
                        Triple(1, "Photo", Icons.Default.Image),
                        Triple(2, "GIF", Icons.Default.GifBox)
                    ).forEach { (idx, label, icon) ->
                        val selected = modeIndex == idx
                        Surface(
                            onClick = { modeIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (selected) 1.25.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("meme_mode_${label.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Title") },
                    placeholder = { Text("e.g., Me after 1 lecture") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meme_title_input")
                )

                when (modeIndex) {
                    0 -> {
                        Text(
                            text = "Pick a sticker",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MEME_STICKER_PACK.chunked(4).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowItems.forEach { option ->
                                        val selected = selectedSticker == option
                                        Surface(
                                            onClick = { selectedSticker = option },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) option.accent.copy(alpha = 0.22f)
                                            else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) option.accent
                                                else MaterialTheme.colorScheme.outlineVariant
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(option.emoji, fontSize = 20.sp)
                                                Text(
                                                    text = option.tag,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) option.accent
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gallery", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val hasPerm = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPerm) {
                                        runCatching {
                                            val (file, uri) = ChatMediaHelper.createCameraCaptureTarget(context)
                                            pendingCameraFile = file
                                            cameraLauncher.launch(uri)
                                        }
                                    } else {
                                        cameraPermLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Camera", maxLines = 1)
                            }
                        }
                        val uri = pickedMediaUri
                        if (uri != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                MemeMediaImage(
                                    uriString = uri,
                                    isGif = uri.lowercase().contains(".gif"),
                                    contentDescription = "Selected meme preview",
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    onClick = { pickedMediaUri = null },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove image", tint = Color.White)
                                }
                            }
                        }
                    }

                    else -> {
                        OutlinedButton(
                            onClick = {
                                galleryPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.GifBox, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (pickedMediaUri != null) "GIF Selected (Change)" else "Pick GIF from Gallery")
                        }
                        OutlinedTextField(
                            value = gifUrlInput,
                            onValueChange = { gifUrlInput = it.trim() },
                            label = { Text("Or paste GIF URL") },
                            placeholder = { Text("https://.../funny.gif") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        val previewUri = pickedMediaUri ?: gifUrlInput.takeIf { it.startsWith("http") }
                        if (previewUri != null) {
                            MemeMediaImage(
                                uriString = previewUri,
                                isGif = true,
                                contentDescription = "GIF preview",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(280) },
                    label = { Text("Caption (Optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (members.size > 1) {
                    Text(
                        text = "Posted by",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        members.forEach { m ->
                            FilterChip(
                                selected = startedBy == m,
                                onClick = { startedBy = m },
                                label = { Text(m) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val mediaVal = when (activeKind) {
                                MemeMediaKind.STICKER -> selectedSticker.emoji
                                MemeMediaKind.PHOTO -> pickedMediaUri.orEmpty()
                                MemeMediaKind.GIF -> pickedMediaUri ?: gifUrlInput
                                MemeMediaKind.PLAIN -> ""
                            }
                            val encoded = encodeMemeBackstory(
                                kind = activeKind,
                                mediaValue = mediaVal,
                                stickerTag = selectedSticker.tag,
                                caption = caption
                            )
                            onSave(title, encoded, startedBy)
                        },
                        enabled = canSave,
                        modifier = Modifier.testTag("submit_meme_button")
                    ) {
                        Text("Post Meme")
                    }
                }
            }
        }
    }
}
