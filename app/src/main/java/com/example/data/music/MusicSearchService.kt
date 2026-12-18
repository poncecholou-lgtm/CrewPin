package com.example.data.music

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.OkHttpClient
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
    val genre: String
) {
    val spotifySearchUrl: String
        get() = "https://open.spotify.com/search/${urlEncode("$title $artist")}"

    val youtubeSearchUrl: String
        get() = "https://www.youtube.com/results?search_query=${urlEncode("$title $artist official audio")}"

    val youtubeMusicSearchUrl: String
        get() = "https://music.youtube.com/search?q=${urlEncode("$title $artist")}"

    private fun urlEncode(value: String): String =
        URLEncoder.encode(value.trim(), "UTF-8").replace("+", "%20")
}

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
    private val api: ItunesSearchApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(client)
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

    suspend fun resolveBestMatch(title: String, artist: String): MusicSearchResult? {
        val query = "$title $artist".trim()
        if (query.isBlank()) return null
        return searchSongs(query, limit = 3).getOrNull()?.firstOrNull()
    }
}
