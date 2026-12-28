package com.example.data.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.data.local.CrewMessageEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

enum class ChatMediaType {
    IMAGE,
    CAMERA,
    FILE,
    VOICE
}

data class ChatAttachment(
    val type: ChatMediaType,
    val label: String,
    val uriString: String,
    val thumbUriString: String? = null,
    val sizeBytes: Long = 0L,
    val durationSec: Int = 0
)

fun encodeChatMedia(
    type: ChatMediaType,
    label: String,
    uriString: String,
    sizeBytes: Long = 0L,
    durationSec: Int = 0
): Pair<String, String> {
    val refLabel = when (type) {
        ChatMediaType.IMAGE -> "MEDIA:IMG"
        ChatMediaType.CAMERA -> "MEDIA:CAM"
        ChatMediaType.FILE -> "MEDIA:FILE:${sizeBytes.coerceAtLeast(0L)}"
        ChatMediaType.VOICE -> "MEDIA:VOICE:${durationSec.coerceAtLeast(1)}"
    }.take(60)
    val safeLabel = label.replace("|", " ").trim().take(120).ifBlank {
        when (type) {
            ChatMediaType.IMAGE -> "Photo"
            ChatMediaType.CAMERA -> "Camera Photo"
            ChatMediaType.FILE -> "Attachment"
            ChatMediaType.VOICE -> "Voice Message"
        }
    }
    val cleanUri = uriString.trim()
    val maxPayloadLen = when {
        cleanUri.startsWith("data:audio/", ignoreCase = true) -> 195_000
        cleanUri.startsWith("data:image/", ignoreCase = true) -> 85_000
        else -> 1450
    }
    val payload = "$safeLabel|$cleanUri".take(maxPayloadLen)
    return refLabel to payload
}

/**
 * Splits a `data:audio/...;base64,...` URI into its MIME type and raw Base64 payload.
 */
fun parseAudioDataUri(uriString: String): Pair<String, String>? {
    val clean = uriString.trim()
    if (!clean.startsWith("data:audio/", ignoreCase = true)) return null
    val markerIdx = clean.indexOf(";base64,", ignoreCase = true)
    if (markerIdx <= 5) return null
    val mime = clean.substring(5, markerIdx).lowercase(Locale.ROOT).ifBlank { "audio/mp4" }
    val body = clean.substring(markerIdx + 8).trim()
    if (body.isBlank()) return null
    return mime to body
}

fun isAudioDataUri(uriString: String?): Boolean =
    !uriString.isNullOrBlank() && uriString.trim().startsWith("data:audio/", ignoreCase = true)

fun parseChatAttachment(message: CrewMessageEntity): ChatAttachment? {
    val ref = message.refLabel
    if (!ref.startsWith("MEDIA:")) return null
    val parts = message.content.split("|", limit = 2)
    val label = parts.getOrNull(0)?.trim().orEmpty()
    val uriString = parts.getOrNull(1)?.trim().orEmpty()
    val thumb = message.thumbUri?.trim()?.takeIf { it.isNotBlank() }

    return when {
        ref == "MEDIA:IMG" -> ChatAttachment(
            type = ChatMediaType.IMAGE,
            label = label.ifBlank { "Photo" },
            uriString = uriString,
            thumbUriString = thumb
        )
        ref == "MEDIA:CAM" -> ChatAttachment(
            type = ChatMediaType.CAMERA,
            label = label.ifBlank { "Camera Photo" },
            uriString = uriString,
            thumbUriString = thumb
        )
        ref.startsWith("MEDIA:FILE") -> {
            if (uriString.isBlank()) return null
            ChatAttachment(
                type = ChatMediaType.FILE,
                label = label.ifBlank { "File" },
                uriString = uriString,
                thumbUriString = thumb,
                sizeBytes = ref.removePrefix("MEDIA:FILE:").toLongOrNull() ?: 0L
            )
        }
        ref.startsWith("MEDIA:VOICE") -> {
            if (uriString.isBlank()) return null
            ChatAttachment(
                type = ChatMediaType.VOICE,
                label = label.ifBlank { "Voice Message" },
                uriString = uriString,
                thumbUriString = thumb,
                durationSec = ref.removePrefix("MEDIA:VOICE:").toIntOrNull() ?: 0
            )
        }
        else -> null
    }
}

object ChatMediaHelper {
    private const val MEDIA_DIR_NAME = "crew_media"

    fun authority(context: Context): String = "${context.packageName}.fileprovider"

    fun mediaDir(context: Context): File = File(context.filesDir, MEDIA_DIR_NAME).apply {
        if (!exists()) mkdirs()
    }

    fun createCameraCaptureTarget(context: Context): Pair<File, Uri> {
        val file = File(mediaDir(context), "cam_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val contentUri = FileProvider.getUriForFile(context, authority(context), file)
        return file to contentUri
    }

    fun copyUriToInternalMedia(
        context: Context,
        sourceUri: Uri,
        prefix: String,
        fallbackExt: String
    ): Result<ChatMediaCopyResult> = runCatching {
        val (displayName, sizeBytes) = readDisplayNameAndSize(context, sourceUri)
        val mime = context.contentResolver.getType(sourceUri)
        val extFromMime = mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
        val extFromName = displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
            .takeIf { it.isNotBlank() && it.length <= 8 }
        val safeExt = extFromName ?: extFromMime ?: fallbackExt
        val file = File(mediaDir(context), "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$safeExt")

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        } ?: error("Could not read selected file")

        // Some pickers return no MIME type or file name for GIFs. Rename by content
        // so the saved file keeps a .gif name and never falls back to a static thumbnail.
        var finalFile = file
        if (!safeExt.equals("gif", ignoreCase = true) && hasGifHeader(file)) {
            val gifFile = File(file.parentFile, "${file.nameWithoutExtension}.gif")
            if (file.renameTo(gifFile)) finalFile = gifFile
        }

        val actualSize = finalFile.length().takeIf { it > 0L } ?: sizeBytes
        ChatMediaCopyResult(
            file = finalFile,
            internalUriString = Uri.fromFile(finalFile).toString(),
            displayName = displayName,
            sizeBytes = actualSize
        )
    }

    private fun hasGifHeader(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(4)
            var read = 0
            while (read < header.size) {
                val count = input.read(header, read, header.size - read)
                if (count < 0) break
                read += count
            }
            read == header.size &&
                header[0] == 'G'.code.toByte() &&
                header[1] == 'I'.code.toByte() &&
                header[2] == 'F'.code.toByte() &&
                header[3] == '8'.code.toByte()
        }
    }.getOrDefault(false)

    fun readDisplayNameAndSize(context: Context, uri: Uri): Pair<String, Long> {
        var name = "Attachment"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        return name to size
    }

    fun toShareableUri(context: Context, uriString: String): Uri? = runCatching {
        val parsed = Uri.parse(uriString)
        val filePath = parsed.path
        if (parsed.scheme == "file" && filePath != null) {
            val file = File(filePath)
            if (file.exists()) FileProvider.getUriForFile(context, authority(context), file) else null
        } else {
            parsed
        }
    }.getOrNull()

    fun openFile(context: Context, uriString: String, label: String): Boolean {
        val shareUri = toShareableUri(context, uriString) ?: return false
        val ext = label.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(shareUri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching {
            context.startActivity(Intent.createChooser(viewIntent, label))
            true
        }.getOrDefault(false)
    }

    fun formatFileSize(bytes: Long): String = when {
        bytes <= 0L -> "File"
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
    }

    fun formatDuration(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val m = safe / 60
        val s = safe % 60
        return String.format(Locale.US, "%d:%02d", m, s)
    }
}

data class ChatMediaCopyResult(
    val file: File,
    val internalUriString: String,
    val displayName: String,
    val sizeBytes: Long
)

class VoiceMessageRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L
    private var currentExt: String = "m4a"
    private var currentMime: String = "audio/mp4"

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    fun lastOutputExtension(): String = currentExt
    fun lastOutputMimeType(): String = currentMime

    private data class RecordingProfile(
        val ext: String,
        val mime: String,
        val outputFormat: Int,
        val encoder: Int,
        val sampleRate: Int,
        val bitRate: Int
    )

    @Suppress("DEPRECATION")
    fun startRecording(): Result<File> {
        stopSilently()
        val profiles = listOf(
            RecordingProfile(
                ext = "m4a",
                mime = "audio/mp4",
                outputFormat = MediaRecorder.OutputFormat.MPEG_4,
                encoder = MediaRecorder.AudioEncoder.AAC,
                sampleRate = SPEECH_SAMPLE_RATE_HZ,
                bitRate = SPEECH_BITRATE_BPS
            ),
            RecordingProfile(
                ext = "m4a",
                mime = "audio/mp4",
                outputFormat = MediaRecorder.OutputFormat.MPEG_4,
                encoder = MediaRecorder.AudioEncoder.AAC,
                sampleRate = 16_000,
                bitRate = 24_000
            ),
            RecordingProfile(
                ext = "3gp",
                mime = "audio/3gpp",
                outputFormat = MediaRecorder.OutputFormat.THREE_GPP,
                encoder = MediaRecorder.AudioEncoder.AMR_NB,
                sampleRate = 8_000,
                bitRate = 12_200
            )
        )
        var lastError: Throwable? = null
        for (profile in profiles) {
            val file = File(
                ChatMediaHelper.mediaDir(context),
                "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.${profile.ext}"
            )
            val attempt = runCatching {
                val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(context)
                } else {
                    MediaRecorder()
                }
                mediaRecorder.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(profile.outputFormat)
                    setAudioEncoder(profile.encoder)
                    setAudioChannels(1)
                    setAudioEncodingBitRate(profile.bitRate)
                    setAudioSamplingRate(profile.sampleRate)
                    setMaxDuration(MAX_DURATION_MS)
                    setOutputFile(file.absolutePath)
                    prepare()
                    start()
                }
                recorder = mediaRecorder
                outputFile = file
                currentExt = profile.ext
                currentMime = profile.mime
                startedAtMs = System.currentTimeMillis()
                _isRecording.value = true
                file
            }
            if (attempt.isSuccess) return attempt
            lastError = attempt.exceptionOrNull()
            android.util.Log.w(
                "CrewMedia",
                "Voice profile ${profile.ext}/${profile.sampleRate}Hz failed: ${lastError?.message}"
            )
            stopSilently()
            runCatching { file.delete() }
            outputFile = null
        }
        return Result.failure(lastError ?: IllegalStateException("Microphone recorder unavailable on this device."))
    }

    companion object {
        const val SPEECH_BITRATE_BPS = 24_000
        const val SPEECH_SAMPLE_RATE_HZ = 22_050
        const val MAX_DURATION_MS = 60_000
        const val MAX_DURATION_SEC = 60
    }

    fun stopAndSave(): Pair<String, Int>? {
        val file = outputFile ?: return null
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        val stoppedOk = runCatching { recorder?.stop() }.isSuccess
        runCatching { recorder?.release() }
        recorder = null
        outputFile = null
        _isRecording.value = false
        if (!stoppedOk || !file.exists() || file.length() < 128L) {
            runCatching { file.delete() }
            return null
        }
        return Uri.fromFile(file).toString() to durationSec
    }

    fun cancelAndDelete() {
        val file = outputFile
        stopSilently()
        runCatching { file?.delete() }
        outputFile = null
    }

    private fun stopSilently() {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        _isRecording.value = false
    }
}

class VoiceMessagePlayer {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null
    private var probeJob: Job? = null

    private val _activeUri = MutableStateFlow<String?>(null)
    val activeUri: StateFlow<String?> = _activeUri.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private val _positionSec = MutableStateFlow(0)
    val positionSec: StateFlow<Int> = _positionSec.asStateFlow()

    private val _errorUri = MutableStateFlow<String?>(null)
    val errorUri: StateFlow<String?> = _errorUri.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    fun cycleSpeed(): Float {
        val next = when (_playbackSpeed.value) {
            1.0f -> 1.5f
            1.5f -> 2.0f
            else -> 1.0f
        }
        _playbackSpeed.value = next
        mediaPlayer?.let { applyPlaybackSpeed(it, next) }
        return next
    }

    fun seekTo(fraction: Float) {
        val player = mediaPlayer ?: return
        val safeFraction = fraction.coerceIn(0f, 1f)
        runCatching {
            val dur = player.duration.coerceAtLeast(1)
            val targetMs = (dur * safeFraction).toInt()
            player.seekTo(targetMs)
            _progress.value = safeFraction
            _positionSec.value = targetMs / 1000
        }
    }

    private fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params = player.playbackParams
                params.speed = speed
                player.playbackParams = params
            }
        }
    }

    fun toggle(context: Context, uriString: String, scope: CoroutineScope) {
        val cleanUri = uriString.trim()
        if (_activeUri.value == cleanUri && (_isPlaying.value || _isLoading.value)) {
            stop()
            return
        }
        stop()
        _errorUri.value = null
        _errorMessage.value = null

        val logUri = cleanUri.take(120)
        if (cleanUri.isBlank()) {
            markError(cleanUri, "Voice message URL is missing.")
            android.util.Log.e("CrewMedia", "Voice play failed: blank URI")
            return
        }

        val isInlineAudio = isAudioDataUri(cleanUri)
        val cachedInlineFile: File? = if (isInlineAudio) {
            resolveInlineAudioToCacheFile(context.applicationContext, cleanUri)
        } else null

        if (isInlineAudio && cachedInlineFile == null) {
            markError(cleanUri, "Couldn't decode voice message.")
            android.util.Log.e("CrewMedia", "Voice play failed: corrupt inline data URI='$logUri'")
            return
        }

        val parsed = if (isInlineAudio) null else runCatching { Uri.parse(cleanUri) }.getOrNull()
        if (!isInlineAudio && parsed == null) {
            markError(cleanUri, "Invalid voice message link.")
            android.util.Log.e("CrewMedia", "Voice play failed: invalid URI='$logUri'")
            return
        }

        val localFile: File? = when {
            cachedInlineFile != null -> cachedInlineFile
            cleanUri.startsWith("file://", ignoreCase = true) -> {
                val filePath = parsed?.path
                if (filePath.isNullOrBlank() || !File(filePath).exists()) {
                    markError(cleanUri, "Voice file isn't available on this device.")
                    android.util.Log.e(
                        "CrewMedia",
                        "Voice play failed: missing local file uri='$logUri'"
                    )
                    return
                }
                File(filePath)
            }
            else -> null
        }

        _activeUri.value = cleanUri
        _isLoading.value = true
        _isPlaying.value = false
        _progress.value = 0f
        _positionSec.value = 0

        val mp = MediaPlayer()
        mediaPlayer = mp
        mp.setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .build()
        )
        mp.setOnPreparedListener { player ->
            if (mediaPlayer !== player) {
                runCatching { player.release() }
                return@setOnPreparedListener
            }
            _isLoading.value = false
            _isPlaying.value = true
            _errorUri.value = null
            _errorMessage.value = null
            applyPlaybackSpeed(player, _playbackSpeed.value)
            runCatching { player.start() }.onFailure { err ->
                android.util.Log.e("CrewMedia", "Voice start failed uri='$logUri'", err)
                stop()
                markError(cleanUri, err.localizedMessage ?: "Couldn't play voice message.")
                return@setOnPreparedListener
            }
            tickerJob?.cancel()
            tickerJob = scope.launch(Dispatchers.Main) {
                while (isActive && _isPlaying.value && mediaPlayer === player) {
                    val dur = runCatching { player.duration }.getOrDefault(0).coerceAtLeast(1)
                    val pos = runCatching { player.currentPosition }.getOrDefault(0).coerceAtLeast(0)
                    _progress.value = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                    _positionSec.value = pos / 1000
                    delay(100L)
                }
            }
        }
        mp.setOnCompletionListener {
            stop()
        }
        mp.setOnErrorListener { player, what, extra ->
            if (mediaPlayer !== player) return@setOnErrorListener true
            android.util.Log.e(
                "CrewMedia",
                "Voice MediaPlayer error what=$what extra=$extra uri='$logUri' isInline=$isInlineAudio"
            )
            stop()
            markError(cleanUri, "Couldn't play. Tap to retry.")
            if (isRemoteHttpUrl(cleanUri)) {
                probeHttpStatusForDiagnostics(cleanUri, scope)
            }
            true
        }

        val setupResult = runCatching {
            when {
                localFile != null -> {
                    java.io.FileInputStream(localFile).use { fis ->
                        mp.setDataSource(fis.fd)
                    }
                }
                isRemoteHttpUrl(cleanUri) -> {
                    mp.setDataSource(cleanUri)
                }
                else -> {
                    val safeUri = parsed ?: throw IllegalArgumentException("Invalid audio URI")
                    mp.setDataSource(context.applicationContext, safeUri)
                }
            }
            mp.prepareAsync()
        }
        setupResult.onFailure { err ->
            android.util.Log.e(
                "CrewMedia",
                "Voice prepareAsync failed uri='$logUri' isInline=$isInlineAudio isLocal=${localFile != null} err=${err.message}",
                err
            )
            stop()
            markError(cleanUri, err.localizedMessage ?: "Couldn't play. Tap to retry.")
            if (isRemoteHttpUrl(cleanUri)) {
                probeHttpStatusForDiagnostics(cleanUri, scope)
            }
        }
    }

    private fun resolveInlineAudioToCacheFile(context: Context, dataUri: String): File? = runCatching {
        val (mime, base64Body) = parseAudioDataUri(dataUri) ?: return null
        val ext = when {
            mime.contains("3gpp") -> "3gp"
            mime.contains("ogg") -> "ogg"
            mime.contains("mpeg") -> "mp3"
            mime.contains("wav") -> "wav"
            else -> "m4a"
        }
        val cacheDir = File(context.cacheDir, "voice_cache").apply { if (!exists()) mkdirs() }
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(dataUri.toByteArray(Charsets.UTF_8))
            .take(10)
            .joinToString("") { "%02x".format(it) }
        val target = File(cacheDir, "voice_$digest.$ext")
        if (target.exists() && target.length() > 128L) {
            return target
        }
        val bytes = android.util.Base64.decode(base64Body, android.util.Base64.DEFAULT)
        if (bytes.size < 128) return null
        val tmp = File(cacheDir, "voice_${digest}.tmp")
        FileOutputStream(tmp).use { it.write(bytes) }
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            FileOutputStream(target).use { it.write(bytes) }
            tmp.delete()
        }
        target
    }.getOrNull()

    private fun markError(uriString: String, message: String) {
        _errorUri.value = uriString
        _errorMessage.value = message
    }

    private fun probeHttpStatusForDiagnostics(url: String, scope: CoroutineScope) {
        probeJob?.cancel()
        probeJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val conn = (java.net.URL(url).openConnection() as java.net.HttpURLConnection).apply {
                    requestMethod = "HEAD"
                    connectTimeout = 6000
                    readTimeout = 6000
                    instanceFollowRedirects = true
                }
                val code = conn.responseCode
                val msg = conn.responseMessage.orEmpty()
                conn.disconnect()
                android.util.Log.e("CrewMedia", "Voice diagnostic HEAD http=$code ($msg) url='$url'")
                if (code == 402 || code == 403 || code == 404) {
                    _errorMessage.value = when (code) {
                        402 -> "Storage billing required (HTTP 402)."
                        403 -> "Access denied (HTTP 403). Check Storage rules."
                        else -> "Voice file not found (HTTP 404)."
                    }
                }
            }.onFailure { err ->
                android.util.Log.w("CrewMedia", "Voice diagnostic HEAD failed url='$url' err=${err.message}")
            }
        }
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        probeJob?.cancel()
        probeJob = null
        val old = mediaPlayer
        mediaPlayer = null
        if (old != null) {
            runCatching { old.setOnPreparedListener(null) }
            runCatching { old.setOnCompletionListener(null) }
            runCatching { old.setOnErrorListener(null) }
            runCatching { old.stop() }
            runCatching { old.release() }
        }
        _isLoading.value = false
        _isPlaying.value = false
        _activeUri.value = null
        _progress.value = 0f
        _positionSec.value = 0
    }
}
