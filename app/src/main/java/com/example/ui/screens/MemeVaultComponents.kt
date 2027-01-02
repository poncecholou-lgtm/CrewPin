package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Shape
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
import com.example.data.local.InsideJokeEntity
import com.example.data.media.ChatMediaHelper
import com.example.data.media.isGifMediaHint
import com.example.data.media.normalizeDirectGifOrMediaUrl
import com.example.ui.components.CrewAsyncImage
import com.example.ui.theme.BadgeTextStyle
import com.example.ui.theme.CrewTheme
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.GoldenAmber
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintPulse
import com.example.ui.theme.SoftRose
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.crewCardShadow
import kotlinx.coroutines.launch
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
    val tokens = CrewTheme.tokens

    val badgeText = when (parsed.kind) {
        MemeMediaKind.STICKER -> "STICKER"
        MemeMediaKind.PHOTO -> "PHOTO"
        MemeMediaKind.GIF -> "GIF"
        MemeMediaKind.PLAIN -> "MEME"
    }

    if (tokens.isSunny) {
        val cardShape = RoundedCornerShape(tokens.cardRadius)
        val kindBadgeBg = when (parsed.kind) {
            MemeMediaKind.STICKER -> tokens.notePink.background
            MemeMediaKind.PHOTO -> tokens.noteMint.background
            MemeMediaKind.GIF -> tokens.softAccent
            MemeMediaKind.PLAIN -> tokens.softAccent
        }
        val kindBadgeFg = when (parsed.kind) {
            MemeMediaKind.STICKER -> tokens.notePink.text
            MemeMediaKind.PHOTO -> tokens.noteMint.text
            MemeMediaKind.GIF -> tokens.accentText
            MemeMediaKind.PLAIN -> tokens.accentText
        }

        Surface(
            shape = cardShape,
            color = tokens.card,
            modifier = Modifier
                .fillMaxWidth()
                .crewCardShadow(cardShape, tokens)
                .testTag("meme_card_${meme.id}")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = meme.title,
                        fontSize = 14.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = kindBadgeBg
                    ) {
                        Text(
                            text = badgeText,
                            style = BadgeTextStyle,
                            color = kindBadgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = tokens.noteYellow.background
                    ) {
                        Text(
                            text = "${meme.useCount}x",
                            style = BadgeTextStyle,
                            color = tokens.badgeYellowText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                when (parsed.kind) {
                    MemeMediaKind.STICKER -> {
                        Surface(
                            shape = RoundedCornerShape(tokens.imageRadius),
                            color = tokens.notePink.background.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(text = parsed.mediaValue, fontSize = 40.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    if (parsed.stickerTag.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = tokens.notePink.background
                                        ) {
                                            Text(
                                                text = parsed.stickerTag.uppercase(),
                                                style = BadgeTextStyle,
                                                color = tokens.notePink.text,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    if (parsed.caption.isNotBlank()) {
                                        Text(
                                            text = parsed.caption,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp,
                                            color = tokens.text
                                        )
                                    }
                                }
                            }
                        }
                    }

                    MemeMediaKind.PHOTO, MemeMediaKind.GIF -> {
                        val isGif = parsed.kind == MemeMediaKind.GIF || isGifMediaHint(parsed.mediaValue)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 320.dp)
                                .clip(RoundedCornerShape(tokens.imageRadius))
                                .background(tokens.cardAlt),
                            contentAlignment = Alignment.Center
                        ) {
                            MemeMediaImage(
                                uriString = parsed.mediaValue,
                                thumbnailModel = meme.thumbUri,
                                useThumbnailForDisplay = true,
                                isGif = isGif,
                                contentDescription = meme.title,
                                aspectRatio = null,
                                shape = RoundedCornerShape(tokens.imageRadius),
                                contentScale = ContentScale.Fit,
                                onClickLoaded = { previewMediaUri = parsed.mediaValue },
                                errorTag = "meme_media_error_${meme.id}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 320.dp)
                            )
                            if (parsed.kind == MemeMediaKind.GIF) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = tokens.mediaBadgeBg,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "GIF",
                                        style = BadgeTextStyle,
                                        color = tokens.whiteOnMedia,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (parsed.caption.isNotBlank()) {
                            Text(
                                text = parsed.caption,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = tokens.muted
                            )
                        }
                    }

                    MemeMediaKind.PLAIN -> {
                        if (parsed.caption.isNotBlank()) {
                            Text(
                                text = parsed.caption,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = tokens.muted
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onPlusOne,
                        shape = RoundedCornerShape(16.dp),
                        color = tokens.softAccent,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "+1 Laugh",
                            fontSize = 13.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.accentText,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    if (meme.startedBy.isNotBlank()) {
                        Text(
                            text = "by ${meme.startedBy}",
                            fontSize = 12.sp,
                            color = tokens.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (onOpenAuthor != null) {
                                        Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable(onClick = onOpenAuthor)
                                            .padding(horizontal = 2.dp, vertical = 6.dp)
                                    } else Modifier
                                )
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    IconButton(onClick = onShare) {
                        CrewIcon(
                            name = "share",
                            contentDescription = "Share meme",
                            tint = tokens.muted,
                            size = 18.dp
                        )
                    }
                    IconButton(onClick = onDelete) {
                        CrewIcon(
                            name = "delete",
                            contentDescription = "Delete meme",
                            tint = tokens.muted,
                            size = 18.dp
                        )
                    }
                }
            }
        }
    } else {
        val badgeAccent = when (parsed.kind) {
            MemeMediaKind.STICKER -> tokens.tilePink.content
            MemeMediaKind.PHOTO -> tokens.accentText
            MemeMediaKind.GIF -> tokens.primary
            MemeMediaKind.PLAIN -> tokens.badgeText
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
                    TagPill(text = "${meme.useCount}x", accent = tokens.badgeText)
                }

                when (parsed.kind) {
                    MemeMediaKind.STICKER -> {
                        val accent = MEME_STICKER_PACK.firstOrNull { it.emoji == parsed.mediaValue }?.accent ?: tokens.tilePink.content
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
                                                color = tokens.whiteOnMedia,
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
                        val isGif = parsed.kind == MemeMediaKind.GIF || isGifMediaHint(parsed.mediaValue)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 320.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            MemeMediaImage(
                                uriString = parsed.mediaValue,
                                thumbnailModel = meme.thumbUri,
                                useThumbnailForDisplay = true,
                                isGif = isGif,
                                contentDescription = meme.title,
                                aspectRatio = null,
                                shape = RoundedCornerShape(14.dp),
                                contentScale = ContentScale.Fit,
                                onClickLoaded = { previewMediaUri = parsed.mediaValue },
                                errorTag = "meme_media_error_${meme.id}",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 320.dp)
                            )
                            if (parsed.kind == MemeMediaKind.GIF) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = tokens.mediaBadgeBg,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = "GIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = tokens.whiteOnMedia,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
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
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = tokens.softAccent,
                                contentColor = tokens.accentText
                            ),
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
                    .background(tokens.fullscreenScrim.copy(alpha = 0.94f))
                    .clickable { previewMediaUri = null },
                contentAlignment = Alignment.Center
            ) {
                MemeMediaImage(
                    uriString = fullUri,
                    isGif = parsed.kind == MemeMediaKind.GIF || isGifMediaHint(fullUri),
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
                    Icon(Icons.Default.Close, contentDescription = "Close preview", tint = tokens.whiteOnMedia)
                }
            }
        }
    }
}

/**
 * Renders photos and animated GIFs (both local and remote HTTPS) through CrewAsyncImage
 * with animated loading skeleton and tap-to-retry error UI.
 */
@Composable
fun MemeMediaImage(
    uriString: String,
    isGif: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    thumbnailModel: String? = null,
    useThumbnailForDisplay: Boolean = false,
    aspectRatio: Float? = null,
    shape: Shape = RoundedCornerShape(14.dp),
    onClickLoaded: (() -> Unit)? = null,
    errorTag: String? = null,
    contentScale: ContentScale = ContentScale.Crop
) {
    CrewAsyncImage(
        model = uriString,
        thumbnailModel = thumbnailModel,
        useThumbnailForDisplay = useThumbnailForDisplay && !isGif,
        contentDescription = contentDescription,
        contentScale = contentScale,
        aspectRatio = aspectRatio,
        shape = shape,
        showRetryText = true,
        onClickLoaded = onClickLoaded,
        errorTag = errorTag,
        modifier = modifier
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddMemeDialog(
    members: List<String>,
    onDismiss: () -> Unit,
    onSave: suspend (
        title: String,
        modeKind: String,
        localMediaUri: String?,
        externalGifUrl: String?,
        stickerEmoji: String,
        stickerTag: String,
        caption: String,
        startedBy: String
    ) -> Result<Unit>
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
    var isUploading by remember { mutableStateOf(false) }
    var uploadError by remember { mutableStateOf<String?>(null) }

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
                uploadError = null
                if (isGifMime || isGifMediaHint(targetUri)) modeIndex = 2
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
            uploadError = null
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

    val canSave = !isUploading && title.isNotBlank() && when (modeIndex) {
        0 -> true
        1 -> pickedMediaUri != null || caption.isNotBlank()
        else -> pickedMediaUri != null || gifUrlInput.isNotBlank() || caption.isNotBlank()
    }

    val tokens = CrewTheme.tokens
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { if (!isUploading) onDismiss() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (tokens.isSunny) tokens.card else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState())
                .testTag("add_meme_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Drop a Meme",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (tokens.isSunny) tokens.text else MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = onDismiss, enabled = !isUploading) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = tokens.muted
                    )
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
                            onClick = {
                                if (!isUploading) {
                                    modeIndex = idx
                                    uploadError = null
                                }
                            },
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
                    enabled = !isUploading,
                    shape = RoundedCornerShape(14.dp),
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
                                            onClick = { if (!isUploading) selectedSticker = option },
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
                                enabled = !isUploading,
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
                                enabled = !isUploading,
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
                                    .aspectRatio(4f / 3f)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                MemeMediaImage(
                                    uriString = uri,
                                    isGif = isGifMediaHint(uri),
                                    contentDescription = "Selected meme preview",
                                    aspectRatio = 4f / 3f,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                )
                                IconButton(
                                    enabled = !isUploading,
                                    onClick = { pickedMediaUri = null },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove image", tint = CrewTheme.tokens.whiteOnMedia)
                                }
                            }
                        }
                    }

                    else -> {
                        OutlinedButton(
                            enabled = !isUploading,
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
                            onValueChange = {
                                gifUrlInput = it.trim()
                                uploadError = null
                            },
                            enabled = !isUploading,
                            label = { Text("Or paste GIF URL") },
                            placeholder = { Text("https://media.giphy.com/.../giphy.gif") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        val normalizedGifPreview = remember(gifUrlInput) {
                            normalizeDirectGifOrMediaUrl(gifUrlInput)
                        }
                        val previewUri = pickedMediaUri ?: normalizedGifPreview.takeIf { it.startsWith("https://") }
                        if (previewUri != null) {
                            MemeMediaImage(
                                uriString = previewUri,
                                isGif = true,
                                contentDescription = "GIF preview",
                                aspectRatio = 4f / 3f,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(280) },
                    enabled = !isUploading,
                    label = { Text("Caption (Optional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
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
                                enabled = !isUploading,
                                onClick = { startedBy = m },
                                label = { Text(m) }
                            )
                        }
                    }
                }

                if (!uploadError.isNullOrBlank()) {
                    Text(
                        text = uploadError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                isUploading = true
                                uploadError = null
                                val modeName = when (activeKind) {
                                    MemeMediaKind.STICKER -> "STICKER"
                                    MemeMediaKind.PHOTO -> "PHOTO"
                                    MemeMediaKind.GIF -> "GIF"
                                    MemeMediaKind.PLAIN -> "PLAIN"
                                }
                                val res = onSave(
                                    title,
                                    modeName,
                                    pickedMediaUri,
                                    gifUrlInput.takeIf { it.isNotBlank() },
                                    selectedSticker.emoji,
                                    selectedSticker.tag,
                                    caption,
                                    startedBy
                                )
                                isUploading = false
                                res.onSuccess {
                                    onDismiss()
                                }.onFailure { err ->
                                    uploadError = err.message ?: "Upload failed. Try again."
                                }
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.primary,
                            contentColor = tokens.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("submit_meme_button")
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = tokens.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sending...")
                        } else {
                            Text("Post Meme", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
        }
    }
}
