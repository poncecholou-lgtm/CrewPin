package com.example.ui.components

import androidx.compose.ui.draw.drawBehind
import android.net.Uri
import android.util.Log
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.media.isDeviceLocalUri
import com.example.data.media.isGifMediaHint
import com.example.data.media.isValidFirebaseDownloadUrl
import java.io.File

private const val TAG = "CrewMedia"

/**
 * Shared stateful image/GIF renderer used across Chat, Vault, Memes, Capsules, Profiles, and Hangout.
 * - Shows an animated pulse skeleton while loading.
 * - Uses fixed aspect ratio (when provided) so layouts never jump.
 * - Never renders a blank row or empty gray box: on blank/missing/failed URLs, shows a
 *   "Couldn't load. Tap to retry." card (or compact retry icon for small thumbnails/avatars).
 * - Animates GIFs automatically via the app-wide Coil ImageLoaderFactory.
 */
@Composable
fun CrewAsyncImage(
    model: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    thumbnailModel: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    aspectRatio: Float? = null,
    shape: Shape = RoundedCornerShape(12.dp),
    showRetryText: Boolean = true,
    compactFallback: Boolean = false,
    useThumbnailForDisplay: Boolean = false,
    onClickLoaded: (() -> Unit)? = null,
    errorTag: String? = null,
    errorFallback: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    var retryTrigger by remember(model, thumbnailModel) { mutableIntStateOf(0) }
    var fellBackFromThumb by remember(model, thumbnailModel) { mutableStateOf(false) }

    val primaryModel = model?.trim().orEmpty()
    val thumb = thumbnailModel?.trim()?.takeIf { it.isNotBlank() && it != primaryModel }
    // GIFs must always use the full animated file, never the static first-frame thumbnail.
    val allowThumbnail = useThumbnailForDisplay && !isGifMediaHint(primaryModel)
    val activeUri = remember(primaryModel, thumb, allowThumbnail, fellBackFromThumb) {
        when {
            allowThumbnail && !fellBackFromThumb && thumb != null -> thumb
            else -> primaryModel
        }
    }
    val canFallBackFromThumb = allowThumbnail && !fellBackFromThumb && thumb != null && primaryModel.isNotBlank()

    val containerModifier = modifier
        .then(if (aspectRatio != null && aspectRatio > 0f) Modifier.aspectRatio(aspectRatio) else Modifier)
        .clip(shape)

    val isMissingLocalFile = remember(activeUri, retryTrigger) {
        if (activeUri.isBlank()) {
            true
        } else if (activeUri.startsWith("file://", ignoreCase = true)) {
            val path = Uri.parse(activeUri).path
            path.isNullOrBlank() || !File(path).exists()
        } else {
            false
        }
    }

    val decodedDataBytes = remember(activeUri) {
        if (activeUri.startsWith("data:image/", ignoreCase = true)) {
            val commaIdx = activeUri.indexOf(',')
            if (commaIdx > 0) {
                val base64Part = activeUri.substring(commaIdx + 1).trim()
                runCatching {
                    android.util.Base64.decode(base64Part, android.util.Base64.DEFAULT)
                }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val isBrokenDataUri = activeUri.startsWith("data:image/", ignoreCase = true) && decodedDataBytes == null
    if (isMissingLocalFile || isBrokenDataUri) {
        if (canFallBackFromThumb) {
            LaunchedEffect(activeUri, retryTrigger) { fellBackFromThumb = true }
            Box(modifier = containerModifier) {
                CrewImageSkeleton(modifier = Modifier.fillMaxSize())
            }
            return
        }
        Log.w(
            TAG,
            "Broken/unreadable media uri='${activeUri.take(120)}' isLocal=${isDeviceLocalUri(activeUri)} hasTokenUrl=${isValidFirebaseDownloadUrl(activeUri)} desc='$contentDescription'"
        )
        if (errorFallback != null) {
            Box(modifier = containerModifier, contentAlignment = Alignment.Center) {
                errorFallback()
            }
        } else {
            CrewImageErrorState(
                modifier = containerModifier,
                shape = shape,
                showRetryText = showRetryText,
                compactFallback = compactFallback,
                errorTag = errorTag,
                onRetry = {
                    fellBackFromThumb = false
                    retryTrigger += 1
                }
            )
        }
        return
    }

    val requestData: Any = decodedDataBytes ?: activeUri
    val imageRequest = remember(requestData, activeUri, retryTrigger, context) {
        ImageRequest.Builder(context)
            .data(requestData)
            .apply {
                if (retryTrigger > 0) {
                    memoryCachePolicy(CachePolicy.DISABLED)
                    diskCachePolicy(CachePolicy.DISABLED)
                    setParameter("retry", retryTrigger, memoryCacheKey = null)
                }
            }
            .build()
    }

    SubcomposeAsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = containerModifier
    ) {
        when (val state = painter.state) {
            is AsyncImagePainter.State.Loading, is AsyncImagePainter.State.Empty -> {
                CrewImageSkeleton(
                    modifier = Modifier.fillMaxSize()
                )
            }

            is AsyncImagePainter.State.Error -> {
                val throwable = state.result.throwable
                val httpCode = (throwable as? coil.network.HttpException)?.response?.code
                Log.e(
                    TAG,
                    "Image load failed http=${httpCode ?: "n/a"} uri='$activeUri' hasTokenUrl=${isValidFirebaseDownloadUrl(activeUri)} isLocal=${isDeviceLocalUri(activeUri)} desc='$contentDescription' err=${throwable.javaClass.simpleName}: ${throwable.message}",
                    throwable
                )
                if (canFallBackFromThumb) {
                    LaunchedEffect(activeUri, retryTrigger) { fellBackFromThumb = true }
                    CrewImageSkeleton(modifier = Modifier.fillMaxSize())
                } else if (errorFallback != null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        errorFallback()
                    }
                } else {
                    CrewImageErrorState(
                        modifier = Modifier.fillMaxSize(),
                        shape = shape,
                        showRetryText = showRetryText,
                        compactFallback = compactFallback,
                        errorTag = errorTag,
                        onRetry = {
                            fellBackFromThumb = false
                            retryTrigger += 1
                        }
                    )
                }
            }

            is AsyncImagePainter.State.Success -> {
                SubcomposeAsyncImageContent(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (onClickLoaded != null) {
                                Modifier.clickable(onClick = onClickLoaded)
                            } else {
                                Modifier
                            }
                        )
                )
            }
        }
    }
}

@Composable
fun CrewImageSkeleton(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "crew_img_skeleton")
    val alpha = transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crew_img_skeleton_alpha"
    )
    val color = MaterialTheme.colorScheme.surfaceContainerHighest
    // Reading the value while drawing avoids recomposing on every frame
    Box(modifier = modifier.drawBehind { drawRect(color = color, alpha = alpha.value) })
}

@Composable
fun CrewImageErrorState(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    showRetryText: Boolean = true,
    compactFallback: Boolean = false,
    errorTag: String? = null,
    onRetry: () -> Unit
) {
    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .minimumInteractiveComponentSize()
            .clickable(onClick = onRetry)
            .then(if (errorTag != null) Modifier.testTag(errorTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (compactFallback) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = "Couldn't load image. Tap to retry.",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Column(
                modifier = Modifier.padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.BrokenImage,
                    contentDescription = "Couldn't load image",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(26.dp)
                )
                if (showRetryText) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Couldn't load. Tap to retry.",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
