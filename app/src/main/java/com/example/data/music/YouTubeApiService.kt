package com.example.data.music

import android.accounts.Account
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

const val YOUTUBE_READONLY_SCOPE = "https://www.googleapis.com/auth/youtube.readonly"

class YouTubeUnauthorizedException : Exception("YouTube access expired. Please reconnect.")

class YouTubeApiException(
    message: String,
    val httpCode: Int,
    val actionUrl: String? = null,
    val isApiDisabled: Boolean = false
) : Exception(message)

data class ParsedYouTubeApiError(
    val userMessage: String,
    val actionUrl: String? = null,
    val isApiDisabled: Boolean = false
)

internal fun parseYouTubeApiError(
    httpCode: Int,
    rawBody: String,
    errorLabel: String
): ParsedYouTubeApiError {
    val trimmed = rawBody.trim()
    val rawMessage = runCatching {
        JSONObject(trimmed).optJSONObject("error")?.optString("message").orEmpty()
    }.getOrNull().orEmpty().replace("\n", " ").trim()

    val reason = runCatching {
        val errObj = JSONObject(trimmed).optJSONObject("error")
        val firstReason = errObj?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason").orEmpty()
        if (firstReason.isNotBlank()) {
            firstReason
        } else {
            val details = errObj?.optJSONArray("details")
            var found = ""
            if (details != null) {
                for (i in 0 until details.length()) {
                    val d = details.optJSONObject(i) ?: continue
                    val r = d.optString("reason")
                    if (r.isNotBlank()) {
                        found = r
                        break
                    }
                }
            }
            found
        }
    }.getOrNull().orEmpty()

    val activationUrl = Regex("""https://console\.(?:developers|cloud)\.google\.com/[^\s"'<>\\]+""")
        .find(trimmed)
        ?.value
        ?.trimEnd('.', ',', ';', ')')

    val apiDisabled = httpCode == 403 && (
        reason.equals("accessNotConfigured", ignoreCase = true) ||
            reason.equals("SERVICE_DISABLED", ignoreCase = true) ||
            trimmed.contains("accessNotConfigured", ignoreCase = true) ||
            trimmed.contains("SERVICE_DISABLED", ignoreCase = true) ||
            rawMessage.contains("has not been used in project", ignoreCase = true) ||
            trimmed.contains("has not been used in project", ignoreCase = true) ||
            rawMessage.contains("it is disabled", ignoreCase = true) ||
            trimmed.contains("it is disabled", ignoreCase = true)
        )

    if (apiDisabled) {
        return ParsedYouTubeApiError(
            userMessage = "YouTube Data API v3 isn't enabled yet for this app's Google Cloud project. Enable it in Cloud Console (then wait 1–2 min) and tap Try again.",
            actionUrl = activationUrl,
            isApiDisabled = true
        )
    }

    if (httpCode == 403 && (reason.contains("quota", ignoreCase = true) || trimmed.contains("quotaExceeded", ignoreCase = true))) {
        return ParsedYouTubeApiError(
            userMessage = "YouTube API daily quota is full right now. Try again later.",
            actionUrl = null,
            isApiDisabled = false
        )
    }

    val cleanDetail = rawMessage.take(200)
    val msg = if (cleanDetail.isNotBlank()) {
        "$errorLabel ($httpCode): $cleanDetail"
    } else {
        "$errorLabel (HTTP $httpCode)"
    }
    return ParsedYouTubeApiError(userMessage = msg, actionUrl = activationUrl)
}

data class YouTubeChannelProfile(
    val id: String,
    val title: String,
    val handle: String,
    val avatarUrl: String?,
    val channelUrl: String
)

data class YouTubePlaylistItem(
    val id: String,
    val title: String,
    val itemCount: Int,
    val thumbnailUrl: String?,
    val playlistUrl: String
)

data class YouTubeVideoItem(
    val id: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String?,
    val videoUrl: String
)

data class YouTubeSubscriptionItem(
    val id: String,
    val title: String,
    val thumbnailUrl: String?,
    val channelUrl: String
)

/**
 * Helper around Google Identity Services AuthorizationClient for requesting
 * real OAuth 2.0 access tokens scoped to YouTube read-only data.
 */
object YouTubeOAuthHelper {
    const val GOOGLE_ACCOUNT_TYPE = "com.google"
    private val youTubeScope = Scope(YOUTUBE_READONLY_SCOPE)

    /**
     * Builds Android's zero-permission Google account chooser intent so users can
     * explicitly pick which Google account to connect (or add a new one) instead of
     * silently reusing the app's primary/cached account.
     */
    fun createGoogleAccountPickerIntent(selectedAccountEmail: String? = null): Intent {
        val selectedAccount = selectedAccountEmail
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?.let { Account(it, GOOGLE_ACCOUNT_TYPE) }
        return AccountManager.newChooseAccountIntent(
            selectedAccount,
            null,
            arrayOf(GOOGLE_ACCOUNT_TYPE),
            null,
            null,
            null,
            null
        )
    }

    fun extractPickedGoogleAccountEmail(data: Intent?): String? {
        return data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    fun authorize(
        context: Context,
        accountEmail: String? = null,
        onAuthorized: (accessToken: String) -> Unit,
        onNeedsResolution: (IntentSenderRequest) -> Unit,
        onError: (String) -> Unit
    ) {
        val requestBuilder = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(youTubeScope))
        val cleanEmail = accountEmail?.trim()?.takeIf { it.isNotBlank() }
        if (cleanEmail != null) {
            requestBuilder.setAccount(Account(cleanEmail, GOOGLE_ACCOUNT_TYPE))
        }
        val request = requestBuilder.build()
        Identity.getAuthorizationClient(context)
            .authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        onNeedsResolution(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
                    } else {
                        onError("Couldn't open Google permission prompt for YouTube.")
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        onAuthorized(token)
                    } else {
                        onError("Google didn't return a YouTube access token.")
                    }
                }
            }
            .addOnFailureListener { err ->
                onError(err.localizedMessage ?: "Couldn't authorize YouTube access.")
            }
    }

    fun handleAuthorizationResult(
        context: Context,
        data: Intent?,
        onAuthorized: (accessToken: String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (data == null) {
            onError("YouTube sign-in was canceled.")
            return
        }
        runCatching {
            val result: AuthorizationResult = Identity.getAuthorizationClient(context)
                .getAuthorizationResultFromIntent(data)
            val token = result.accessToken
            if (!token.isNullOrBlank()) {
                onAuthorized(token)
            } else {
                onError("YouTube permission wasn't granted.")
            }
        }.onFailure { err ->
            onError(err.localizedMessage ?: "Couldn't finish YouTube sign-in.")
        }
    }
}

class YouTubeApiService {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun fetchMyChannel(accessToken: String): Result<YouTubeChannelProfile?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://www.googleapis.com/youtube/v3/channels?part=snippet&mine=true",
                    accessToken = accessToken,
                    errorLabel = "YouTube channel error"
                )
                val item = json.optJSONArray("items")?.optJSONObject(0) ?: return@runCatching null
                val id = item.optString("id")
                val snippet = item.optJSONObject("snippet") ?: return@runCatching null
                val title = snippet.optString("title").trim().ifBlank { "YouTube Channel" }
                val handle = snippet.optString("customUrl").trim()
                val thumb = bestThumbnail(snippet.optJSONObject("thumbnails"))
                val channelUrl = if (handle.isNotBlank()) {
                    "https://www.youtube.com/${if (handle.startsWith("@")) handle else "@$handle"}"
                } else {
                    "https://www.youtube.com/channel/$id"
                }
                YouTubeChannelProfile(
                    id = id,
                    title = title,
                    handle = handle,
                    avatarUrl = thumb,
                    channelUrl = channelUrl
                )
            }
        }

    suspend fun fetchMyPlaylists(accessToken: String, maxResults: Int = 15): Result<List<YouTubePlaylistItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://www.googleapis.com/youtube/v3/playlists?part=snippet,contentDetails&mine=true&maxResults=${maxResults.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "YouTube playlists error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        if (id.isBlank()) continue
                        val snippet = obj.optJSONObject("snippet") ?: continue
                        val title = snippet.optString("title").trim().ifBlank { "Untitled Playlist" }
                        val count = obj.optJSONObject("contentDetails")?.optInt("itemCount", 0) ?: 0
                        val thumb = bestThumbnail(snippet.optJSONObject("thumbnails"))
                        add(
                            YouTubePlaylistItem(
                                id = id,
                                title = title,
                                itemCount = count,
                                thumbnailUrl = thumb,
                                playlistUrl = "https://www.youtube.com/playlist?list=$id"
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchLikedVideos(accessToken: String, maxResults: Int = 15): Result<List<YouTubeVideoItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://www.googleapis.com/youtube/v3/videos?part=snippet&myRating=like&maxResults=${maxResults.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "YouTube liked videos error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val id = obj.optString("id").trim()
                        if (id.isBlank()) continue
                        val snippet = obj.optJSONObject("snippet") ?: continue
                        val title = snippet.optString("title").trim().ifBlank { continue }
                        val channel = snippet.optString("channelTitle").trim().ifBlank { "YouTube" }
                        val thumb = bestThumbnail(snippet.optJSONObject("thumbnails"))
                        add(
                            YouTubeVideoItem(
                                id = id,
                                title = title,
                                channelTitle = channel,
                                thumbnailUrl = thumb,
                                videoUrl = "https://www.youtube.com/watch?v=$id"
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchMySubscriptions(accessToken: String, maxResults: Int = 15): Result<List<YouTubeSubscriptionItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://www.googleapis.com/youtube/v3/subscriptions?part=snippet&mine=true&maxResults=${maxResults.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "YouTube subscriptions error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val obj = items.optJSONObject(i) ?: continue
                        val snippet = obj.optJSONObject("snippet") ?: continue
                        val resourceId = snippet.optJSONObject("resourceId")
                        val channelId = resourceId?.optString("channelId")?.trim().orEmpty()
                        if (channelId.isBlank()) continue
                        val title = snippet.optString("title").trim().ifBlank { continue }
                        val thumb = bestThumbnail(snippet.optJSONObject("thumbnails"))
                        add(
                            YouTubeSubscriptionItem(
                                id = channelId,
                                title = title,
                                thumbnailUrl = thumb,
                                channelUrl = "https://www.youtube.com/channel/$channelId"
                            )
                        )
                    }
                }
            }
        }

    private fun getAuthedJson(url: String, accessToken: String, errorLabel: String): JSONObject {
        val req = Request.Builder()
            .url(url)
            .header("Authorization", "Bearer $accessToken")
            .build()
        return httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 401) throw YouTubeUnauthorizedException()
            if (!resp.isSuccessful) {
                val parsed = parseYouTubeApiError(resp.code, raw, errorLabel)
                throw YouTubeApiException(
                    message = parsed.userMessage,
                    httpCode = resp.code,
                    actionUrl = parsed.actionUrl,
                    isApiDisabled = parsed.isApiDisabled
                )
            }
            JSONObject(raw)
        }
    }

    private fun bestThumbnail(thumbnails: JSONObject?): String? {
        if (thumbnails == null) return null
        val keys = listOf("medium", "high", "default")
        for (key in keys) {
            val url = thumbnails.optJSONObject(key)?.optString("url")
            if (!url.isNullOrBlank() && url.startsWith("https://", ignoreCase = true)) {
                return url
            }
        }
        return null
    }
}
