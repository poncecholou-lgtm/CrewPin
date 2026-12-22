package com.example.data.music

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    @Json(name = "resultCount") val resultCount: Int = 0,
    @Json(name = "results") val results: List<ItunesTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesTrackDto(
    @Json(name = "trackId") val trackId: Long? = null,
    @Json(name = "trackName") val trackName: String? = null,
    @Json(name = "artistName") val artistName: String? = null,
    @Json(name = "collectionName") val collectionName: String? = null,
    @Json(name = "artworkUrl100") val artworkUrl100: String? = null,
    @Json(name = "previewUrl") val previewUrl: String? = null,
    @Json(name = "trackViewUrl") val trackViewUrl: String? = null,
    @Json(name = "primaryGenreName") val primaryGenreName: String? = null
)

data class MusicSearchResult(
    val id: String,
    val title: String,
    val artist: String,
    val albumName: String,
    val artworkUrl: String?,
    val previewUrl: String?,
    val appleMusicUrl: String?,
    val genre: String,
    val spotifyUrl: String? = null
) {
    val spotifySearchUrl: String
        get() = "https://open.spotify.com/search/${urlEncode("$title $artist")}"

    val openSpotifyUrl: String
        get() = spotifyUrl?.takeIf { it.startsWith("https://", ignoreCase = true) } ?: spotifySearchUrl

    val youtubeSearchUrl: String
        get() = "https://www.youtube.com/results?search_query=${urlEncode("$title $artist official audio")}"

    val youtubeMusicSearchUrl: String
        get() = "https://music.youtube.com/search?q=${urlEncode("$title $artist")}"

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")
}

data class ChartHitTrack(
    val rank: Int,
    val track: MusicSearchResult
)

data class MusicLinkMetadata(
    val platform: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val canonicalUrl: String
)

private interface ItunesSearchApi {
    @GET("search")
    suspend fun searchSongs(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 15
    ): ItunesSearchResponse
}

class MusicSearchRepository {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private val api: ItunesSearchApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
            .create(ItunesSearchApi::class.java)
    }

    suspend fun searchSongs(query: String, limit: Int = 15): Result<List<MusicSearchResult>> {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return Result.success(emptyList())
        return runCatching {
            val response = api.searchSongs(term = trimmed, limit = limit)
            response.results.mapNotNull { dto ->
                val title = dto.trackName?.trim().orEmpty()
                val artist = dto.artistName?.trim().orEmpty()
                if (title.isBlank()) return@mapNotNull null
                val hiResArtwork = dto.artworkUrl100
                    ?.replace("100x100bb", "400x400bb")
                    ?.replace("http://", "https://")
                MusicSearchResult(
                    id = dto.trackId?.toString() ?: "${title}_${artist}",
                    title = title,
                    artist = artist.ifBlank { "Unknown Artist" },
                    albumName = dto.collectionName?.trim().orEmpty(),
                    artworkUrl = hiResArtwork,
                    previewUrl = dto.previewUrl?.replace("http://", "https://"),
                    appleMusicUrl = dto.trackViewUrl?.replace("http://", "https://"),
                    genre = dto.primaryGenreName?.trim().orEmpty()
                )
            }
        }
    }

    suspend fun fetchTopHits(countryCode: String = "us", limit: Int = 20): Result<List<ChartHitTrack>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cc = countryCode.lowercase().takeIf { it.length == 2 } ?: "us"
                val req = Request.Builder()
                    .url("https://itunes.apple.com/$cc/rss/topsongs/limit=$limit/json")
                    .build()
                val body = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Top hits feed returned HTTP ${resp.code}")
                    resp.body?.string() ?: error("Empty chart response")
                }
                val root = JSONObject(body)
                val feed = root.getJSONObject("feed")
                val entries = feed.optJSONArray("entry") ?: JSONArray().apply {
                    feed.optJSONObject("entry")?.let { put(it) }
                }
                val out = mutableListOf<ChartHitTrack>()
                for (i in 0 until entries.length()) {
                    val entry = entries.optJSONObject(i) ?: continue
                    val title = entry.optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val artist = entry.optJSONObject("im:artist")?.optString("label")?.trim()
                        .orEmpty().ifBlank { "Various Artists" }
                    val album = entry.optJSONObject("im:collection")
                        ?.optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
                    val genre = entry.optJSONObject("category")
                        ?.optJSONObject("attributes")?.optString("label")?.trim().orEmpty()
                    val trackId = entry.optJSONObject("id")
                        ?.optJSONObject("attributes")?.optString("im:id")
                        ?.takeIf { it.isNotBlank() } ?: "chart_${cc}_$i"
                    val appleUrl = entry.optJSONObject("id")?.optString("label")
                        ?.replace("http://", "https://")

                    val images = entry.optJSONArray("im:image")
                    val rawArt = images?.optJSONObject(images.length() - 1)?.optString("label")
                    val artwork = rawArt
                        ?.replace("170x170bb", "400x400bb")
                        ?.replace("100x100bb", "400x400bb")
                        ?.replace("http://", "https://")

                    var previewUrl: String? = null
                    val links = entry.optJSONArray("link")
                    if (links != null) {
                        for (j in 0 until links.length()) {
                            val attrs = links.optJSONObject(j)?.optJSONObject("attributes") ?: continue
                            if (attrs.optString("im:assetType") == "preview" ||
                                attrs.optString("type").startsWith("audio/")
                            ) {
                                previewUrl = attrs.optString("href").replace("http://", "https://")
                                break
                            }
                        }
                    }

                    out += ChartHitTrack(
                        rank = i + 1,
                        track = MusicSearchResult(
                            id = trackId,
                            title = title,
                            artist = artist,
                            albumName = album,
                            artworkUrl = artwork,
                            previewUrl = previewUrl,
                            appleMusicUrl = appleUrl,
                            genre = genre
                        )
                    )
                }
                out
            }
        }

    suspend fun resolveMusicLinkMetadata(rawUrl: String): Result<MusicLinkMetadata> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = rawUrl.trim()
                val normalized = when {
                    trimmed.startsWith("http://") -> "https://" + trimmed.removePrefix("http://")
                    trimmed.startsWith("https://") -> trimmed
                    else -> "https://$trimmed"
                }
                val encoded = URLEncoder.encode(normalized, "UTF-8")
                val isSpotify = normalized.contains("spotify.com", ignoreCase = true)
                val isYouTube = normalized.contains("youtube.com", ignoreCase = true) ||
                    normalized.contains("youtu.be", ignoreCase = true)

                when {
                    isSpotify -> {
                        val req = Request.Builder()
                            .url("https://open.spotify.com/oembed?url=$encoded")
                            .build()
                        val jsonStr = httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("Could not read Spotify link (HTTP ${resp.code})")
                            resp.body?.string() ?: error("Empty Spotify response")
                        }
                        val obj = JSONObject(jsonStr)
                        val title = obj.optString("title").trim().ifBlank { "Spotify Track" }
                        val thumb = obj.optString("thumbnail_url").takeIf { it.isNotBlank() }
                        MusicLinkMetadata(
                            platform = "Spotify",
                            title = title,
                            artist = "From Spotify",
                            thumbnailUrl = thumb,
                            canonicalUrl = normalized
                        )
                    }

                    isYouTube -> {
                        val ytTarget = normalized.replace("music.youtube.com", "www.youtube.com", ignoreCase = true)
                        val ytEncoded = URLEncoder.encode(ytTarget, "UTF-8")
                        val req = Request.Builder()
                            .url("https://www.youtube.com/oembed?url=$ytEncoded&format=json")
                            .build()
                        val jsonStr = httpClient.newCall(req).execute().use { resp ->
                            if (!resp.isSuccessful) error("Could not read YouTube link (HTTP ${resp.code})")
                            resp.body?.string() ?: error("Empty YouTube response")
                        }
                        val obj = JSONObject(jsonStr)
                        val rawTitle = obj.optString("title").trim().ifBlank { "YouTube Song" }
                        val author = obj.optString("author_name").trim()
                            .removeSuffix(" - Topic")
                            .ifBlank { "YouTube" }
                        val thumb = obj.optString("thumbnail_url").takeIf { it.isNotBlank() }
                        // Split "Artist - Song Title" cleanly when present
                        val parts = rawTitle.split(" - ", limit = 2)
                        val (parsedArtist, parsedTitle) = if (parts.size == 2 && parts[0].length in 2..40) {
                            parts[0].trim() to parts[1].trim()
                        } else {
                            author to rawTitle
                        }
                        MusicLinkMetadata(
                            platform = "YouTube",
                            title = parsedTitle,
                            artist = parsedArtist,
                            thumbnailUrl = thumb,
                            canonicalUrl = normalized
                        )
                    }

                    else -> error("Paste a Spotify or YouTube link (spotify.com, youtube.com, or youtu.be)")
                }
            }
        }

    suspend fun resolveBestMatch(title: String, artist: String): MusicSearchResult? {
        val query = "$title $artist".trim()
        if (query.isBlank()) return null
        return searchSongs(query, limit = 3).getOrNull()?.firstOrNull()
    }
}
