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
    val payload = "$safeLabel|${uriString.trim()}".take(1450)
    return refLabel to payload
}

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
        if (parsed.scheme == "file" && parsed.path != null) {
            val file = File(parsed.path!!)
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

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    @Suppress("DEPRECATION")
    fun startRecording(): Result<File> = runCatching {
        stopSilently()
        val file = File(
            ChatMediaHelper.mediaDir(context),
            "voice_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.m4a"
        )
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(96_000)
            setAudioSamplingRate(44_100)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        outputFile = file
        startedAtMs = System.currentTimeMillis()
        _isRecording.value = true
        file
    }.onFailure {
        stopSilently()
        outputFile?.delete()
        outputFile = null
    }

    fun stopAndSave(): Pair<String, Int>? {
        val file = outputFile ?: return null
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        val stoppedOk = runCatching { recorder?.stop() }.isSuccess
        runCatching { recorder?.release() }
        recorder = null
        outputFile = null
        _isRecording.value = false
        if (!stoppedOk || !file.exists() || file.length() < 256L) {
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

    fun toggle(context: Context, uriString: String, scope: CoroutineScope) {
        val cleanUri = uriString.trim()
        if (_activeUri.value == cleanUri && (_isPlaying.value || _isLoading.value)) {
            stop()
            return
        }
        stop()
        _errorUri.value = null
        _errorMessage.value = null

        if (cleanUri.isBlank()) {
            markError(cleanUri, "Voice message URL is missing.")
            android.util.Log.e("CrewMedia", "Voice play failed: blank URI")
            return
        }

        val parsed = runCatching { Uri.parse(cleanUri) }.getOrNull()
        if (parsed == null) {
            markError(cleanUri, "Invalid voice message link.")
            android.util.Log.e("CrewMedia", "Voice play failed: invalid URI='$cleanUri'")
            return
        }

        if (cleanUri.startsWith("file://", ignoreCase = true)) {
            val filePath = parsed.path
            if (filePath.isNullOrBlank() || !File(filePath).exists()) {
                markError(cleanUri, "Voice file isn't available on this device.")
                android.util.Log.e(
                    "CrewMedia",
                    "Voice play failed: missing local file uri='$cleanUri' hasTokenUrl=${isValidFirebaseDownloadUrl(cleanUri)}"
                )
                return
            }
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
            runCatching { player.start() }.onFailure { err ->
                android.util.Log.e("CrewMedia", "Voice start failed uri='$cleanUri'", err)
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
                "Voice MediaPlayer error what=$what extra=$extra uri='$cleanUri' hasTokenUrl=${isValidFirebaseDownloadUrl(cleanUri)}"
            )
            stop()
            markError(cleanUri, "Couldn't play. Tap to retry.")
            if (isRemoteHttpUrl(cleanUri)) {
                probeHttpStatusForDiagnostics(cleanUri, scope)
            }
            true
        }

        val setupResult = runCatching {
            if (isRemoteHttpUrl(cleanUri)) {
                mp.setDataSource(cleanUri)
            } else {
                mp.setDataSource(context.applicationContext, parsed)
            }
            mp.prepareAsync()
        }
        setupResult.onFailure { err ->
            android.util.Log.e(
                "CrewMedia",
                "Voice prepareAsync failed uri='$cleanUri' isLocal=${isDeviceLocalUri(cleanUri)} err=${err.message}",
                err
            )
            stop()
            markError(cleanUri, err.localizedMessage ?: "Couldn't play. Tap to retry.")
            if (isRemoteHttpUrl(cleanUri)) {
                probeHttpStatusForDiagnostics(cleanUri, scope)
            }
        }
    }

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
