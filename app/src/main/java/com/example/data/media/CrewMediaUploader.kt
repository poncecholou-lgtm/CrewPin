package com.example.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "CrewMedia"
const val MAX_IMAGE_LONG_SIDE_PX = 1600
const val IMAGE_JPEG_QUALITY = 80
const val THUMB_MAX_LONG_SIDE_PX = 400
const val THUMB_JPEG_QUALITY = 75

/**
 * True when any hint (URI, URL, file name, label, or MIME type) points to a GIF.
 * Use this before choosing a static thumbnail so animated GIFs always load their full file.
 */
fun isGifMediaHint(vararg hints: String?): Boolean = hints.any { raw ->
    val value = raw?.trim()?.lowercase(Locale.ROOT) ?: return@any false
    value.contains(".gif") ||
        value.contains("image/gif") ||
        value.contains("format=gif") ||
        value == "gif"
}

data class UploadedMediaUrls(
    val downloadUrl: String,
    val thumbUrl: String?,
    val isGif: Boolean,
    val sizeBytes: Long,
    val usedInlineFallback: Boolean = false
)

data class PendingChatUpload(
    val id: String,
    val type: ChatMediaType,
    val label: String,
    val localPreviewUri: String,
    val senderName: String,
    val extensionHint: String = "jpg",
    val mimeTypeHint: String = "image/jpeg",
    val sizeBytes: Long = 0L,
    val durationSec: Int = 0,
    val statusText: String = "Sending...",
    val errorMessage: String? = null,
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null
)

data class PendingChatMessage(
    val id: String,
    val crewId: String,
    val content: String,
    val senderName: String,
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val refLabel: String = "",
    val statusText: String = "Waiting for connection...",
    val errorMessage: String? = null,
    val isFailed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class PreparedImagePayload(
    val fullBytes: ByteArray,
    val thumbBytes: ByteArray?,
    val contentType: String,
    val extension: String,
    val isGif: Boolean
)

/**
 * Pure sizing math kept outside Android Bitmap APIs for deterministic unit testing.
 */
fun computeScaledDimensions(width: Int, height: Int, maxLongSide: Int): Pair<Int, Int> {
    if (width <= 0 || height <= 0 || maxLongSide <= 0) return width.coerceAtLeast(1) to height.coerceAtLeast(1)
    val currentMax = max(width, height)
    if (currentMax <= maxLongSide) return width to height
    val scale = maxLongSide.toDouble() / currentMax.toDouble()
    val targetW = (width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (height * scale).roundToInt().coerceAtLeast(1)
    return targetW to targetH
}

fun isValidFirebaseDownloadUrl(url: String?): Boolean {
    val clean = url?.trim().orEmpty()
    if (!clean.startsWith("https://", ignoreCase = true)) return false
    val host = runCatching { java.net.URI(clean).host?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
    val isStorageHost = host.contains("firebasestorage.googleapis.com") || host.contains("storage.googleapis.com")
    return isStorageHost && clean.contains("token=", ignoreCase = true)
}

fun isDeviceLocalUri(url: String?): Boolean {
    val clean = url?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return clean.startsWith("file://") || clean.startsWith("content://")
}

fun isRemoteHttpUrl(url: String?): Boolean {
    val clean = url?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return clean.startsWith("https://") || clean.startsWith("http://")
}

/**
 * Normalizes common Giphy / Imgur webpage URLs into direct GIF asset URLs.
 */
fun normalizeDirectGifOrMediaUrl(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return ""
    val httpsUrl = if (trimmed.startsWith("http://", ignoreCase = true)) {
        "https://" + trimmed.substring("http://".length)
    } else {
        trimmed
    }
    if (!httpsUrl.startsWith("https://", ignoreCase = true)) return httpsUrl

    // https://giphy.com/gifs/some-slug-AbCdEf12345 -> https://media.giphy.com/media/AbCdEf12345/giphy.gif
    val giphyPageRegex = Regex("^https://(?:www\\.)?giphy\\.com/gifs/(?:[a-zA-Z0-9\\-]+-)?([a-zA-Z0-9]+)(?:[/?#].*)?$")
    giphyPageRegex.find(httpsUrl)?.let { match ->
        val id = match.groupValues[1]
        return "https://media.giphy.com/media/$id/giphy.gif"
    }
    val giphyMediaRegex = Regex("^https://(?:www\\.)?giphy\\.com/media/([a-zA-Z0-9]+)(?:/.*)?$")
    giphyMediaRegex.find(httpsUrl)?.let { match ->
        val id = match.groupValues[1]
        return "https://media.giphy.com/media/$id/giphy.gif"
    }
    if (httpsUrl.endsWith(".gifv", ignoreCase = true)) {
        return httpsUrl.dropLast(1)
    }
    return httpsUrl
}

fun isHtmlSharePageHost(url: String): Boolean {
    val lower = url.lowercase(Locale.ROOT)
    return (lower.contains("tenor.com/view/") || lower.contains("tenor.com/b")) && !lower.contains("media.tenor.com")
}

object CrewMediaUploader {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Resolves & validates an external GIF URL (supporting Tenor/Giphy share links and verifying
     * that the server serves an image rather than an HTML 200 page or 403/404 error).
     */
    suspend fun resolveAndValidateExternalGifUrl(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val normalized = normalizeDirectGifOrMediaUrl(rawUrl)
            if (!normalized.startsWith("https://", ignoreCase = true)) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid https:// GIF URL."))
            }

            var candidate = normalized
            if (isHtmlSharePageHost(candidate)) {
                val resolvedFromHtml = extractTenorGifFromSharePage(candidate)
                if (resolvedFromHtml != null) {
                    Log.d(TAG, "Resolved Tenor share URL $candidate -> $resolvedFromHtml")
                    candidate = resolvedFromHtml
                } else {
                    return@withContext Result.failure(
                        IllegalArgumentException("That Tenor page couldn't be resolved to a direct GIF. Copy the direct media.tenor.com GIF link instead.")
                    )
                }
            }

            // Probe headers to confirm HTTP 200 image/* rather than an HTML page or dead link
            val headReq = Request.Builder()
                .url(candidate)
                .head()
                .header("Accept", "image/gif,image/webp,image/apng,image/*,*/*;q=0.8")
                .header("User-Agent", "CrewPinAndroid/1.0")
                .build()

            val probeResult = runCatching {
                httpClient.newCall(headReq).execute().use { resp ->
                    resp.code to (resp.header("Content-Type") ?: "")
                }
            }

            val (code, contentType) = probeResult.getOrNull() ?: (0 to "")
            if (code == 405 || code == 403 || code == 0) {
                // Some CDNs disallow HEAD; try lightweight ranged GET
                val getReq = Request.Builder()
                    .url(candidate)
                    .header("Range", "bytes=0-64")
                    .header("Accept", "image/gif,image/webp,image/*,*/*;q=0.8")
                    .header("User-Agent", "CrewPinAndroid/1.0")
                    .build()
                httpClient.newCall(getReq).execute().use { resp ->
                    val getCode = resp.code
                    val getType = resp.header("Content-Type") ?: ""
                    Log.d(TAG, "GIF probe GET $candidate -> HTTP $getCode type=$getType")
                    if (getCode !in 200..299) {
                        return@withContext Result.failure(
                            IllegalStateException("GIF URL returned HTTP $getCode. Try another direct .gif link.")
                        )
                    }
                    if (getType.isNotBlank() && !getType.startsWith("image/", ignoreCase = true) && !getType.contains("octet-stream")) {
                        return@withContext Result.failure(
                            IllegalArgumentException("URL points to $getType instead of an image/GIF.")
                        )
                    }
                }
            } else {
                Log.d(TAG, "GIF probe HEAD $candidate -> HTTP $code type=$contentType")
                if (code !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("GIF URL returned HTTP $code. Try another direct .gif link.")
                    )
                }
                if (contentType.isNotBlank() && !contentType.startsWith("image/", ignoreCase = true) && !contentType.contains("octet-stream")) {
                    return@withContext Result.failure(
                        IllegalArgumentException("URL points to $contentType instead of an image/GIF.")
                    )
                }
            }

            Result.success(candidate)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "GIF URL validation failed for $rawUrl", e)
            Result.failure(e)
        }
    }

    private fun extractTenorGifFromSharePage(pageUrl: String): String? = runCatching {
        val req = Request.Builder()
            .url(pageUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36")
            .build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val html = resp.body?.string().orEmpty()
            val mediaTenorRegex = Regex("""https://media\d*\.tenor\.com/[^"'\s<>]+\.gif""")
            mediaTenorRegex.find(html)?.value ?: run {
                val ogImageRegex = Regex("""<meta\s+(?:property|name)=["']og:image["']\s+content=["'](https://[^"']+)["']""", RegexOption.IGNORE_CASE)
                ogImageRegex.find(html)?.groupValues?.getOrNull(1)
            }
        }
    }.getOrNull()

    /**
     * Compresses photos to max 1600px on the long side at 80% JPEG quality + 400px list thumbnail.
     * Preserves animated GIF bytes while still generating a 400px first-frame JPEG thumbnail.
     */
    suspend fun prepareImagePayload(
        context: Context,
        uriString: String,
        isGifHint: Boolean = false
    ): Result<PreparedImagePayload> = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(uriString)
            val rawBytes = readUriBytes(context, uri)
            require(rawBytes.isNotEmpty()) { "Selected image file is empty." }

            val mime = if (uri.scheme == "content") context.contentResolver.getType(uri).orEmpty() else ""
            val hasGifHeader = rawBytes.size >= 4 &&
                rawBytes[0] == 'G'.code.toByte() &&
                rawBytes[1] == 'I'.code.toByte() &&
                rawBytes[2] == 'F'.code.toByte() &&
                rawBytes[3] == '8'.code.toByte()
            val isGif = isGifHint || mime.contains("gif", ignoreCase = true) || hasGifHeader || isGifMediaHint(uriString)

            if (isGif) {
                val thumbBytes = runCatching {
                    val bmp = decodeSampledBitmap(rawBytes, THUMB_MAX_LONG_SIDE_PX)
                    bmp?.let {
                        val thumb = compressScaledBitmap(it, THUMB_MAX_LONG_SIDE_PX, THUMB_JPEG_QUALITY)
                        if (it !== bmp) bmp.recycle()
                        thumb
                    }
                }.getOrNull()
                return@runCatching PreparedImagePayload(
                    fullBytes = rawBytes,
                    thumbBytes = thumbBytes,
                    contentType = "image/gif",
                    extension = "gif",
                    isGif = true
                )
            }

            val orientation = readExifOrientation(rawBytes)
            val sampled = decodeSampledBitmap(rawBytes, MAX_IMAGE_LONG_SIDE_PX)
                ?: error("Could not decode selected image.")
            val oriented = applyExifOrientation(sampled, orientation)
            if (oriented !== sampled) sampled.recycle()

            val fullBytes = compressScaledBitmap(oriented, MAX_IMAGE_LONG_SIDE_PX, IMAGE_JPEG_QUALITY)
            val thumbBytes = compressScaledBitmap(oriented, THUMB_MAX_LONG_SIDE_PX, THUMB_JPEG_QUALITY)
            oriented.recycle()

            Log.d(
                TAG,
                "Compressed image from ${rawBytes.size}B -> full=${fullBytes.size}B, thumb=${thumbBytes.size}B"
            )
            PreparedImagePayload(
                fullBytes = fullBytes,
                thumbBytes = thumbBytes,
                contentType = "image/jpeg",
                extension = "jpg",
                isGif = false
            )
        }
    }

    /**
     * Compresses and uploads media to Firebase Storage under `crews/{crewId}/{folder}/...`
     * and awaits `getDownloadURL()` before returning. Fails cleanly if Storage is unconfigured
     * or permission is denied so callers never persist broken local URIs to Firestore.
     */
    suspend fun uploadCrewImage(
        context: Context,
        crewId: String,
        folder: String,
        sourceUriString: String,
        isGifHint: Boolean = false
    ): Result<UploadedMediaUrls> {
        val uid = Firebase.auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Sign in with Google before uploading media."))
        }
        val cleanCrewId = crewId.trim()
        if (cleanCrewId.isBlank()) {
            return Result.failure(IllegalStateException("Join or select a crew before uploading media."))
        }

        val payload = prepareImagePayload(context, sourceUriString, isGifHint).getOrElse { err ->
            return Result.failure(err)
        }

        if (!isCloudinaryConfigured()) {
            return prepareCompactInlineFallback(payload)
        }

        return uploadPreparedPayload(
            publicIdBase = "${cleanCrewId}_${folder}_${uid}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}",
            payload = payload
        )
    }

    /**
     * Saves a compressed local copy (full + thumbnail) for Guest Demo mode where there is no Firebase user.
     */
    suspend fun saveCompressedLocalMedia(
        context: Context,
        sourceUriString: String,
        prefix: String,
        isGifHint: Boolean = false
    ): Result<UploadedMediaUrls> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = prepareImagePayload(context, sourceUriString, isGifHint).getOrThrow()
            val dir = ChatMediaHelper.mediaDir(context)
            val baseName = "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
            val fullFile = File(dir, "$baseName.${payload.extension}")
            FileOutputStream(fullFile).use { it.write(payload.fullBytes) }

            val thumbUri = payload.thumbBytes?.let { bytes ->
                val thumbFile = File(dir, "${baseName}_thumb.jpg")
                FileOutputStream(thumbFile).use { it.write(bytes) }
                Uri.fromFile(thumbFile).toString()
            }

            UploadedMediaUrls(
                downloadUrl = Uri.fromFile(fullFile).toString(),
                thumbUrl = thumbUri,
                isGif = payload.isGif,
                sizeBytes = payload.fullBytes.size.toLong()
            )
        }
    }

    suspend fun uploadCrewBinaryFile(
        context: Context,
        crewId: String,
        folder: String,
        sourceUriString: String,
        extension: String,
        mimeType: String
    ): Result<UploadedMediaUrls> {
        val uid = Firebase.auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google before uploading files."))
        val cleanCrewId = crewId.trim()
        if (cleanCrewId.isBlank()) {
            return Result.failure(IllegalStateException("Join or select a crew first."))
        }
        val safeExt = extension.trim().ifBlank { "bin" }.lowercase(Locale.ROOT)
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        val isAudio = safeMime.startsWith("audio/", ignoreCase = true) || safeExt in setOf("m4a", "mp4", "aac", "mp3", "ogg", "3gp")

        val bytes = try {
            withContext(Dispatchers.IO) {
                readUriBytes(context, Uri.parse(sourceUriString))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (bytes.isEmpty()) {
            return Result.failure(IllegalArgumentException("Selected file is empty."))
        }

        if (isAudio) {
            if (isCloudinaryConfigured()) {
                val cloudinaryRes = withContext(Dispatchers.IO) {
                    runCatching {
                        val (cloudName, uploadPreset) = cloudinaryConfig()
                        val url = uploadToCloudinary(
                            cloudName = cloudName,
                            uploadPreset = uploadPreset,
                            bytes = bytes,
                            contentType = safeMime,
                            fileName = "${cleanCrewId}_${folder}_${uid}_${System.currentTimeMillis()}.$safeExt",
                            resourceType = "video"
                        )
                        UploadedMediaUrls(
                            downloadUrl = url,
                            thumbUrl = null,
                            isGif = false,
                            sizeBytes = bytes.size.toLong()
                        )
                    }
                }
                if (cloudinaryRes.isSuccess) return cloudinaryRes
                Log.w(TAG, "Cloudinary audio upload failed, trying inline fallback", cloudinaryRes.exceptionOrNull())
            }
            val inlineRes = prepareInlineAudioFallback(bytes, safeMime)
            if (inlineRes.isSuccess) return inlineRes
            Log.w(TAG, "Audio exceeds inline size (${bytes.size}B); attempting Firebase Storage fallback.")
        }

        return try {
            val ref = Firebase.storage.reference.child(
                "crews/$cleanCrewId/$folder/${uid}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$safeExt"
            )
            val meta = StorageMetadata.Builder().setContentType(safeMime).build()
            ref.putBytes(bytes, meta).await()
            val url = ref.downloadUrl.await().toString()
            require(url.startsWith("https://")) { "Invalid download URL returned by Storage." }
            Log.d(TAG, "Uploaded binary file $safeMime (${bytes.size}B) -> $url")
            Result.success(
                UploadedMediaUrls(
                    downloadUrl = url,
                    thumbUrl = null,
                    isGif = false,
                    sizeBytes = bytes.size.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapStorageException(e))
        }
    }

    private fun prepareInlineAudioFallback(
        bytes: ByteArray,
        mimeType: String
    ): Result<UploadedMediaUrls> {
        val maxRawBytes = 142_000
        if (bytes.size > maxRawBytes) {
            return Result.failure(
                IllegalStateException("Voice note is too long to sync without cloud storage (keep under ~45s).")
            )
        }
        val cleanMime = mimeType.lowercase(Locale.ROOT).takeIf { it.startsWith("audio/") } ?: "audio/mp4"
        val encoded = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
        val dataUri = "data:$cleanMime;base64,$encoded"
        if (dataUri.length > 195_000) {
            return Result.failure(
                IllegalStateException("Voice note exceeded safe sync size (keep under ~45s).")
            )
        }
        Log.d(TAG, "Using inline audio fallback (${bytes.size}B, uriLen=${dataUri.length})")
        return Result.success(
            UploadedMediaUrls(
                downloadUrl = dataUri,
                thumbUrl = null,
                isGif = false,
                sizeBytes = bytes.size.toLong(),
                usedInlineFallback = true
            )
        )
    }

    private suspend fun uploadPreparedPayload(
        publicIdBase: String,
        payload: PreparedImagePayload
    ): Result<UploadedMediaUrls> = withContext(Dispatchers.IO) {
        try {
            val (cloudName, uploadPreset) = cloudinaryConfig()
            val downloadUrl = uploadToCloudinary(
                cloudName = cloudName,
                uploadPreset = uploadPreset,
                bytes = payload.fullBytes,
                contentType = payload.contentType,
                fileName = "$publicIdBase.${payload.extension}"
            )

            val thumbUrl = payload.thumbBytes?.let { thumbBytes ->
                runCatching {
                    uploadToCloudinary(
                        cloudName = cloudName,
                        uploadPreset = uploadPreset,
                        bytes = thumbBytes,
                        contentType = "image/jpeg",
                        fileName = "${publicIdBase}_thumb.jpg"
                    )
                }.onFailure { err ->
                    Log.w(TAG, "Cloudinary thumbnail upload failed (using main URL)", err)
                }.getOrNull()
            }

            Log.d(TAG, "Uploaded media to Cloudinary (${payload.fullBytes.size}B) url=$downloadUrl thumb=$thumbUrl")
            Result.success(
                UploadedMediaUrls(
                    downloadUrl = downloadUrl,
                    thumbUrl = thumbUrl,
                    isGif = payload.isGif,
                    sizeBytes = payload.fullBytes.size.toLong()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            lastUploadError = e.message?.take(140) ?: e.javaClass.simpleName
            Log.e(TAG, "Cloudinary media upload failed: ${e.javaClass.simpleName} ${e.message}", e)
            Result.failure(e)
        }
    }

    @Volatile
    var lastUploadError: String? = null
        internal set

    fun isCloudinaryConfigured(): Boolean {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
        val uploadPreset = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
        val cloudOk = cloudName.isNotBlank() && !cloudName.startsWith("YOUR_", ignoreCase = true)
        val presetOk = uploadPreset.isNotBlank() && !uploadPreset.startsWith("YOUR_", ignoreCase = true)
        return cloudOk && presetOk
    }

    /** Logs media upload readiness at app start without touching upload behavior. */
    fun verifyConfigAtStartup() {
        if (isCloudinaryConfigured()) {
            Log.i(TAG, "Media uploads configured: full quality")
        } else {
            Log.w(TAG, "Media uploads in limited mode: cloud name or upload preset missing/placeholder")
        }
    }

    fun mediaStatusSummary(): String =
        if (isCloudinaryConfigured()) "Uploads: full quality" else "Uploads: limited mode"

    private suspend fun prepareCompactInlineFallback(
        payload: PreparedImagePayload
    ): Result<UploadedMediaUrls> = withContext(Dispatchers.IO) {
        runCatching {
            val sourceBytes = payload.thumbBytes ?: payload.fullBytes
            val maxRawBytes = 42_000
            val jpegBytes = if (!payload.isGif && sourceBytes.size <= maxRawBytes) {
                sourceBytes
            } else {
                val decoded = decodeSampledBitmap(payload.fullBytes, 480)
                    ?: decodeSampledBitmap(sourceBytes, 480)
                    ?: error("Could not create compact preview image.")
                try {
                    val attempts = listOf(
                        380 to 68,
                        340 to 56,
                        300 to 44,
                        260 to 36,
                        220 to 28,
                        180 to 24
                    )
                    var best: ByteArray = compressScaledBitmap(decoded, 180, 22)
                    for ((side, quality) in attempts) {
                        val candidate = compressScaledBitmap(decoded, side, quality)
                        best = candidate
                        if (candidate.size <= maxRawBytes) break
                    }
                    best
                } finally {
                    decoded.recycle()
                }
            }
            val encoded = android.util.Base64.encodeToString(jpegBytes, android.util.Base64.NO_WRAP)
            val dataUri = "data:image/jpeg;base64,$encoded"
            require(dataUri.length <= 84_000) { "Compact preview exceeded safe sync size." }
            Log.d(TAG, "Using compact inline JPEG fallback (${jpegBytes.size}B, uriLen=${dataUri.length}) because Cloudinary is unset")
            UploadedMediaUrls(
                downloadUrl = dataUri,
                thumbUrl = dataUri,
                isGif = false,
                sizeBytes = jpegBytes.size.toLong(),
                usedInlineFallback = true
            )
        }
    }

    private fun cloudinaryConfig(): Pair<String, String> {
        val cloudName = BuildConfig.CLOUDINARY_CLOUD_NAME.trim()
        val uploadPreset = BuildConfig.CLOUDINARY_UPLOAD_PRESET.trim()
        if (!isCloudinaryConfigured()) {
            throw IllegalStateException(
                "Cloudinary is not set up. Add CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET to .env or app secrets, then rebuild."
            )
        }
        return cloudName to uploadPreset
    }

    private fun uploadToCloudinary(
        cloudName: String,
        uploadPreset: String,
        bytes: ByteArray,
        contentType: String,
        fileName: String,
        resourceType: String = "image"
    ): String {
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart(
                "file",
                fileName,
                bytes.toRequestBody(contentType.toMediaTypeOrNull())
            )
            .build()
        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/$resourceType/upload")
            .header("Accept", "application/json")
            .post(multipart)
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiMessage = runCatching {
                    JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
                }.getOrNull().orEmpty()
                val detail = apiMessage.ifBlank { "HTTP ${response.code}" }
                throw IllegalStateException("Cloudinary upload failed: $detail")
            }
            val secureUrl = runCatching {
                JSONObject(body).optString("secure_url")
            }.getOrNull().orEmpty()
            require(secureUrl.startsWith("https://")) {
                "Cloudinary did not return a valid HTTPS image URL."
            }
            return secureUrl
        }
    }

    private fun mapStorageException(e: Exception): Exception {
        if (e is StorageException) {
            val http = e.httpResultCode
            val code = e.errorCode
            val bucket = runCatching { Firebase.storage.reference.bucket }.getOrDefault("unknown")
            Log.e(
                TAG,
                "Firebase Storage error bucket=$bucket errorCode=$code http=$http msg=${e.localizedMessage}",
                e
            )
            val msg = when {
                http == 402 -> "Firebase Storage billing required (HTTP 402). Upgrade project to Blaze with a budget alert or switch media storage."
                code == StorageException.ERROR_BUCKET_NOT_FOUND || http == 404 ->
                    "Cloud Storage bucket not found (HTTP 404 / code $code). Enable Storage on the Blaze plan in Firebase Console."
                http == 403 || code == StorageException.ERROR_NOT_AUTHORIZED ->
                    "Upload blocked (HTTP 403). Check Firebase Storage security rules for crew members."
                else -> e.localizedMessage ?: "Firebase Storage upload failed (HTTP $http / code $code)."
            }
            return IllegalStateException(msg, e)
        }
        Log.e(TAG, "Media upload failed: ${e.javaClass.simpleName} ${e.message}", e)
        return e
    }

    private fun readUriBytes(context: Context, uri: Uri): ByteArray {
        return when (uri.scheme?.lowercase(Locale.ROOT)) {
            "file" -> {
                val path = uri.path ?: error("Invalid file URI")
                File(path).readBytes()
            }
            else -> {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Could not read selected media")
            }
        }
    }

    private fun decodeSampledBitmap(bytes: ByteArray, targetMaxSide: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var inSampleSize = 1
        while (max(rawW / inSampleSize, rawH / inSampleSize) > targetMaxSide * 2) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
    }

    private fun compressScaledBitmap(source: Bitmap, maxLongSide: Int, quality: Int): ByteArray {
        val (targetW, targetH) = computeScaledDimensions(source.width, source.height, maxLongSide)
        val scaled = if (targetW == source.width && targetH == source.height) {
            source
        } else {
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        }
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        if (scaled !== source) {
            scaled.recycle()
        }
        return baos.toByteArray()
    }

    private fun readExifOrientation(bytes: ByteArray): Int = runCatching {
        ByteArrayInputStream(bytes).use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }
}
