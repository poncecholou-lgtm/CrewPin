package com.example.data.music

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

const val SPOTIFY_REDIRECT_URI = "crewpin://spotify-callback"
private const val SPOTIFY_SCOPES =
    "user-read-private user-read-currently-playing user-read-playback-state user-read-recently-played user-top-read user-library-read playlist-read-private"

class SpotifyUnauthorizedException : Exception("Spotify token expired")

class SpotifyRateLimitedException(val retryAfterSeconds: Long) :
    Exception("Spotify rate limit reached. Retrying in ${retryAfterSeconds}s.")

class SpotifyAccessDeniedException(
    message: String = "This Spotify account needs permission or isn't on the app allowlist for this feature.",
    val isScopeMissing: Boolean = false
) : Exception(message)

data class SpotifyTokenSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMs: Long,
    val userId: String = "",
    val displayName: String = "",
    val profileUrl: String = ""
) {
    val isConnected: Boolean
        get() = accessToken.isNotBlank() && refreshToken.isNotBlank()

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtMs <= nowMs + 60_000L
}

data class SpotifyUserProfile(
    val id: String,
    val displayName: String,
    val profileUrl: String,
    val avatarUrl: String?
)

data class SpotifyNowPlayingTrack(
    val trackId: String,
    val title: String,
    val artist: String,
    val albumName: String,
    val artworkUrl: String?,
    val spotifyUrl: String,
    val isPlaying: Boolean,
    val progressMs: Long,
    val durationMs: Long
)

data class SpotifyArtistItem(
    val id: String,
    val name: String,
    val genres: List<String>,
    val imageUrl: String?,
    val spotifyUrl: String
)

data class SpotifyPlaylistItem(
    val id: String,
    val name: String,
    val trackCount: Int,
    val ownerName: String,
    val imageUrl: String?,
    val spotifyUrl: String
)

class SpotifyAuthService {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun clientId(): String = BuildConfig.SPOTIFY_CLIENT_ID.trim()

    fun isConfigured(): Boolean {
        val id = clientId()
        return id.isNotBlank() && !id.startsWith("YOUR_", ignoreCase = true)
    }

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(48)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateState(): String {
        val bytes = ByteArray(18)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildAuthorizeUri(codeVerifier: String, state: String): Uri {
        val challenge = generateCodeChallenge(codeVerifier)
        return Uri.Builder()
            .scheme("https")
            .authority("accounts.spotify.com")
            .appendPath("authorize")
            .appendQueryParameter("client_id", clientId())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("redirect_uri", SPOTIFY_REDIRECT_URI)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("code_challenge", challenge)
            .appendQueryParameter("state", state)
            .appendQueryParameter("scope", SPOTIFY_SCOPES)
            .appendQueryParameter("show_dialog", "true")
            .build()
    }

    fun launchSpotifyAuth(context: Context, codeVerifier: String, state: String): Result<Unit> = runCatching {
        val uri = buildAuthorizeUri(codeVerifier, state)
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    suspend fun exchangeCodeForToken(code: String, codeVerifier: String): Result<SpotifyTokenSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = FormBody.Builder()
                    .add("client_id", clientId())
                    .add("grant_type", "authorization_code")
                    .add("code", code)
                    .add("redirect_uri", SPOTIFY_REDIRECT_URI)
                    .add("code_verifier", codeVerifier)
                    .build()
                val req = Request.Builder()
                    .url("https://accounts.spotify.com/api/token")
                    .post(form)
                    .build()
                val json = httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        val msg = runCatching { JSONObject(raw).optString("error_description") }.getOrNull()
                        error(msg?.takeIf { it.isNotBlank() } ?: "Spotify auth failed (HTTP ${resp.code})")
                    }
                    JSONObject(raw)
                }
                val access = json.getString("access_token")
                val refresh = json.optString("refresh_token").ifBlank { error("Missing Spotify refresh token") }
                val expiresInSec = json.optLong("expires_in", 3600L)
                SpotifyTokenSession(
                    accessToken = access,
                    refreshToken = refresh,
                    expiresAtMs = System.currentTimeMillis() + expiresInSec * 1000L
                )
            }
        }

    suspend fun refreshAccessToken(refreshToken: String): Result<SpotifyTokenSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = FormBody.Builder()
                    .add("client_id", clientId())
                    .add("grant_type", "refresh_token")
                    .add("refresh_token", refreshToken)
                    .build()
                val req = Request.Builder()
                    .url("https://accounts.spotify.com/api/token")
                    .post(form)
                    .build()
                val json = httpClient.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error("Spotify refresh failed (HTTP ${resp.code})")
                    }
                    JSONObject(raw)
                }
                val access = json.getString("access_token")
                val nextRefresh = json.optString("refresh_token").ifBlank { refreshToken }
                val expiresInSec = json.optLong("expires_in", 3600L)
                SpotifyTokenSession(
                    accessToken = access,
                    refreshToken = nextRefresh,
                    expiresAtMs = System.currentTimeMillis() + expiresInSec * 1000L
                )
            }
        }

    suspend fun fetchCurrentUser(accessToken: String): Result<SpotifyUserProfile> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://api.spotify.com/v1/me")
                    .header("Authorization", "Bearer $accessToken")
                    .build()
                val json = httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 401) throw SpotifyUnauthorizedException()
                    val raw = resp.body?.string().orEmpty()
                    if (resp.code == 403) throw buildAccessDeniedException(raw, "Spotify profile")
                    if (!resp.isSuccessful) error(parseSpotifyErrorMessage(raw, "Spotify profile error", resp.code))
                    JSONObject(raw)
                }
                val id = json.optString("id")
                val name = json.optString("display_name").ifBlank { id.ifBlank { "Spotify Listener" } }
                val profileUrl = json.optJSONObject("external_urls")?.optString("spotify")
                    ?.takeIf { it.isNotBlank() }
                    ?: "https://open.spotify.com/user/$id"
                val images = json.optJSONArray("images")
                val avatar = images?.optJSONObject(0)?.optString("url")?.takeIf { it.isNotBlank() }
                SpotifyUserProfile(id = id, displayName = name, profileUrl = profileUrl, avatarUrl = avatar)
            }
        }

    suspend fun fetchCurrentlyPlaying(accessToken: String): Result<SpotifyNowPlayingTrack?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("https://api.spotify.com/v1/me/player/currently-playing")
                    .header("Authorization", "Bearer $accessToken")
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    if (resp.code == 204) return@use null
                    if (resp.code == 401) throw SpotifyUnauthorizedException()
                    if (resp.code == 429) {
                        val retryAfter = resp.header("Retry-After")?.trim()?.toLongOrNull()?.coerceIn(20L, 300L) ?: 40L
                        throw SpotifyRateLimitedException(retryAfter)
                    }
                    val raw = resp.body?.string().orEmpty()
                    if (resp.code == 403) throw buildAccessDeniedException(raw, "Spotify playback")
                    if (!resp.isSuccessful) error(parseSpotifyErrorMessage(raw, "Spotify playback error", resp.code))
                    if (raw.isBlank()) return@use null
                    val root = JSONObject(raw)
                    val item = root.optJSONObject("item") ?: return@use null
                    val trackId = item.optString("id").ifBlank { item.optString("uri") }
                    val title = item.optString("name").trim()
                    if (title.isBlank()) return@use null
                    val artistsArr = item.optJSONArray("artists")
                    val artists = buildList {
                        if (artistsArr != null) {
                            for (i in 0 until artistsArr.length()) {
                                artistsArr.optJSONObject(i)?.optString("name")?.trim()
                                    ?.takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }.joinToString(", ").ifBlank { "Spotify Artist" }
                    val albumObj = item.optJSONObject("album")
                    val albumName = albumObj?.optString("name").orEmpty()
                    val artwork = pickSpotifyImageUrl(albumObj?.optJSONArray("images"))
                    val spotifyUrl = item.optJSONObject("external_urls")?.optString("spotify")
                        ?.takeIf { it.isNotBlank() }
                        ?: "https://open.spotify.com/search/${urlEncode("$title $artists")}"
                    SpotifyNowPlayingTrack(
                        trackId = trackId,
                        title = title,
                        artist = artists,
                        albumName = albumName,
                        artworkUrl = artwork,
                        spotifyUrl = spotifyUrl,
                        isPlaying = root.optBoolean("is_playing", false),
                        progressMs = root.optLong("progress_ms", 0L),
                        durationMs = item.optLong("duration_ms", 0L)
                    )
                }
            }
        }

    suspend fun fetchRecentlyPlayed(accessToken: String, limit: Int = 15): Result<List<MusicSearchResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://api.spotify.com/v1/me/player/recently-played?limit=${limit.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "Spotify recent tracks error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                val seen = HashSet<String>()
                buildList {
                    for (i in 0 until items.length()) {
                        val track = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                        val parsed = parseSpotifyTrackObject(track) ?: continue
                        if (seen.add("${parsed.title.lowercase()}|${parsed.artist.lowercase()}")) {
                            add(parsed)
                        }
                    }
                }
            }
        }

    suspend fun fetchTopTracks(
        accessToken: String,
        timeRange: String = "short_term",
        limit: Int = 15
    ): Result<List<MusicSearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeRange = timeRange.takeIf { it in VALID_TOP_RANGES } ?: "short_term"
            val json = getAuthedJson(
                url = "https://api.spotify.com/v1/me/top/tracks?time_range=$safeRange&limit=${limit.coerceIn(1, 50)}",
                accessToken = accessToken,
                errorLabel = "Spotify top tracks error"
            )
            val items = json.optJSONArray("items") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until items.length()) {
                    val track = items.optJSONObject(i) ?: continue
                    parseSpotifyTrackObject(track)?.let(::add)
                }
            }
        }
    }

    suspend fun fetchTopArtists(
        accessToken: String,
        timeRange: String = "short_term",
        limit: Int = 12
    ): Result<List<SpotifyArtistItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeRange = timeRange.takeIf { it in VALID_TOP_RANGES } ?: "short_term"
            val json = getAuthedJson(
                url = "https://api.spotify.com/v1/me/top/artists?time_range=$safeRange&limit=${limit.coerceIn(1, 50)}",
                accessToken = accessToken,
                errorLabel = "Spotify top artists error"
            )
            val items = json.optJSONArray("items") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until items.length()) {
                    val artist = items.optJSONObject(i) ?: continue
                    val name = artist.optString("name").trim()
                    if (name.isBlank()) continue
                    val id = artist.optString("id").ifBlank { name }
                    val genresArr = artist.optJSONArray("genres")
                    val genres = buildList {
                        if (genresArr != null) {
                            for (g in 0 until minOf(genresArr.length(), 2)) {
                                genresArr.optString(g).trim().takeIf { it.isNotBlank() }?.let(::add)
                            }
                        }
                    }
                    val imageUrl = pickSpotifyImageUrl(artist.optJSONArray("images"))
                    val url = artist.optJSONObject("external_urls")?.optString("spotify")
                        ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                        ?: "https://open.spotify.com/search/${urlEncode(name)}"
                    add(
                        SpotifyArtistItem(
                            id = id,
                            name = name,
                            genres = genres,
                            imageUrl = imageUrl,
                            spotifyUrl = url
                        )
                    )
                }
            }
        }
    }

    suspend fun fetchSavedTracks(accessToken: String, limit: Int = 15): Result<List<MusicSearchResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://api.spotify.com/v1/me/tracks?limit=${limit.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "Spotify liked songs error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val track = items.optJSONObject(i)?.optJSONObject("track") ?: continue
                        parseSpotifyTrackObject(track)?.let(::add)
                    }
                }
            }
        }

    suspend fun fetchUserPlaylists(accessToken: String, limit: Int = 12): Result<List<SpotifyPlaylistItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = getAuthedJson(
                    url = "https://api.spotify.com/v1/me/playlists?limit=${limit.coerceIn(1, 50)}",
                    accessToken = accessToken,
                    errorLabel = "Spotify playlists error"
                )
                val items = json.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val pl = items.optJSONObject(i) ?: continue
                        val name = pl.optString("name").trim()
                        if (name.isBlank()) continue
                        val id = pl.optString("id").ifBlank { name }
                        val count = pl.optJSONObject("tracks")?.optInt("total", 0)
                            ?: pl.optJSONObject("items")?.optInt("total", 0)
                            ?: 0
                        val owner = pl.optJSONObject("owner")?.optString("display_name")?.trim().orEmpty()
                        val imageUrl = pickSpotifyImageUrl(pl.optJSONArray("images"))
                        val url = pl.optJSONObject("external_urls")?.optString("spotify")
                            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                            ?: "https://open.spotify.com/search/${urlEncode(name)}"
                        add(
                            SpotifyPlaylistItem(
                                id = id,
                                name = name,
                                trackCount = count,
                                ownerName = owner,
                                imageUrl = imageUrl,
                                spotifyUrl = url
                            )
                        )
                    }
                }
            }
        }

    suspend fun searchTracks(accessToken: String, query: String, limit: Int = 12): Result<List<MusicSearchResult>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext Result.success(emptyList())
            runCatching {
                val json = getAuthedJson(
                    url = "https://api.spotify.com/v1/search?type=track&limit=${limit.coerceIn(1, 20)}&q=${urlEncode(trimmed)}",
                    accessToken = accessToken,
                    errorLabel = "Spotify search error"
                )
                val items = json.optJSONObject("tracks")?.optJSONArray("items") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until items.length()) {
                        val track = items.optJSONObject(i) ?: continue
                        parseSpotifyTrackObject(track)?.let(::add)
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
            if (resp.code == 401) throw SpotifyUnauthorizedException()
            if (resp.code == 429) {
                val retryAfter = resp.header("Retry-After")?.trim()?.toLongOrNull()?.coerceIn(20L, 300L) ?: 40L
                throw SpotifyRateLimitedException(retryAfter)
            }
            val raw = resp.body?.string().orEmpty()
            if (resp.code == 403) throw buildAccessDeniedException(raw, errorLabel)
            if (!resp.isSuccessful) error(parseSpotifyErrorMessage(raw, errorLabel, resp.code))
            JSONObject(raw)
        }
    }

    private fun buildAccessDeniedException(rawBody: String, label: String): SpotifyAccessDeniedException {
        val detail = extractSpotifyBodyMessage(rawBody)
        val isScopeMissing = detail.contains("scope", ignoreCase = true)
        val message = if (detail.isNotBlank()) {
            "$label (403): $detail"
        } else {
            "$label (403): Spotify blocked this request. Check that the app owner has Spotify Premium and this account is listed under Users & Access in the Spotify Developer Dashboard."
        }
        return SpotifyAccessDeniedException(message = message, isScopeMissing = isScopeMissing)
    }

    private fun parseSpotifyErrorMessage(rawBody: String, label: String, code: Int): String {
        val detail = extractSpotifyBodyMessage(rawBody)
        return if (detail.isNotBlank()) "$label (HTTP $code): $detail" else "$label (HTTP $code)"
    }

    private fun extractSpotifyBodyMessage(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return ""
        val jsonMsg = runCatching {
            val obj = JSONObject(trimmed)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("error_description").takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        return (jsonMsg ?: trimmed).replace("\n", " ").trim().take(240)
    }

    private fun parseSpotifyTrackObject(track: JSONObject): MusicSearchResult? {
        val title = track.optString("name").trim()
        if (title.isBlank()) return null
        val artistsArr = track.optJSONArray("artists")
        val artist = buildList {
            if (artistsArr != null) {
                for (i in 0 until artistsArr.length()) {
                    artistsArr.optJSONObject(i)?.optString("name")?.trim()
                        ?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.joinToString(", ").ifBlank { "Spotify Artist" }
        val albumObj = track.optJSONObject("album")
        val album = albumObj?.optString("name").orEmpty()
        val artwork = pickSpotifyImageUrl(albumObj?.optJSONArray("images"))
        val preview = track.optString("preview_url").takeIf { it.isNotBlank() && it != "null" }
        val spotifyUrl = track.optJSONObject("external_urls")?.optString("spotify")
            ?.takeIf { it.startsWith("https://", ignoreCase = true) }
        val id = track.optString("id").ifBlank { "${title}_$artist" }
        return MusicSearchResult(
            id = "sp_$id",
            title = title,
            artist = artist,
            albumName = album,
            artworkUrl = artwork,
            previewUrl = preview,
            appleMusicUrl = null,
            genre = "Spotify",
            spotifyUrl = spotifyUrl
        )
    }

    private fun pickSpotifyImageUrl(images: org.json.JSONArray?): String? {
        if (images == null || images.length() == 0) return null
        val candidates = buildList {
            for (i in 0 until images.length()) {
                val obj = images.optJSONObject(i) ?: continue
                val url = obj.optString("url")
                val width = obj.optInt("width", 0)
                add(url to width)
            }
        }
        return selectBestSpotifyImageUrl(candidates)
    }

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")

    companion object {
        val VALID_TOP_RANGES = setOf("short_term", "medium_term", "long_term")

        /**
         * Selects the best valid HTTPS artwork URL from Spotify image entries `(url, widthPx)`.
         * Skips blank/"null" entries, upgrades http:// to https://, and prefers medium (~160-360px)
         * thumbnails so album art loads reliably and fast in track lists.
         */
        fun selectBestSpotifyImageUrl(candidates: List<Pair<String?, Int>>): String? {
            val normalized = candidates.mapNotNull { (rawUrl, width) ->
                val clean = rawUrl?.trim().orEmpty()
                if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return@mapNotNull null
                val safeUrl = when {
                    clean.startsWith("https://", ignoreCase = true) -> clean
                    clean.startsWith("http://", ignoreCase = true) -> "https://" + clean.removePrefix("http://")
                    else -> return@mapNotNull null
                }
                safeUrl to width.coerceAtLeast(0)
            }
            if (normalized.isEmpty()) return null
            val medium = normalized.firstOrNull { (_, w) -> w in 160..360 }
            if (medium != null) return medium.first
            val largestSmall = normalized.filter { (_, w) -> w > 0 }.minByOrNull { (_, w) -> kotlin.math.abs(w - 300) }
            return largestSmall?.first ?: normalized.first().first
        }
    }
}
