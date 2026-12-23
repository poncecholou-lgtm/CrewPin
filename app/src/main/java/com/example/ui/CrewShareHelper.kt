package com.example.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.data.local.JamTrackEntity
import java.net.URLEncoder
import java.util.Locale
import kotlin.math.abs

object CrewShareHelper {

    const val DEVELOPER_CONTACT_URL = "https://www.tiktok.com/@hotsauuzzz?_r=1&_t=ZS-9CRue0EJpGX"
    private val CREW_CODE_IN_TEXT_REGEX = Regex("""\bCREW-[A-Z0-9]{4,12}\b""", RegexOption.IGNORE_CASE)
    private val VALID_INVITE_CODE_REGEX = Regex("""^[A-Z0-9\-]{4,16}$""")

    private fun encodeUrlParam(text: String): String =
        URLEncoder.encode(text.trim(), "UTF-8").replace("+", "%20")

    fun crewInviteDeepLink(inviteCode: String): String {
        val clean = inviteCode.trim().uppercase(Locale.US)
        return if (clean.isBlank()) "crewpin://join" else "crewpin://join?code=$clean"
    }

    fun formatCrewInviteShareText(crewName: String, inviteCode: String): String {
        val cleanCode = inviteCode.trim().uppercase(Locale.US)
        val link = crewInviteDeepLink(cleanCode)
        return "Join our live CrewPin group \"$crewName\"!\nTap link: $link\nOr enter code: $cleanCode"
    }

    fun extractInviteCode(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val uriMatch = runCatching { Uri.parse(trimmed) }.getOrNull()
        if (uriMatch != null && uriMatch.scheme.equals("crewpin", ignoreCase = true)) {
            val fromQuery = uriMatch.getQueryParameter("code")
                ?: uriMatch.getQueryParameter("invite")
            val candidate = fromQuery ?: uriMatch.lastPathSegment
            if (!candidate.isNullOrBlank()) {
                val cleaned = candidate.trim().uppercase(Locale.US)
                if (cleaned.matches(VALID_INVITE_CODE_REGEX)) return cleaned
            }
        }
        CREW_CODE_IN_TEXT_REGEX.find(trimmed)?.value?.uppercase(Locale.US)?.let { return it }
        val compact = trimmed.uppercase(Locale.US).replace(Regex("""\s+"""), "")
        if (compact.matches(VALID_INVITE_CODE_REGEX)) return compact
        return trimmed.uppercase(Locale.US)
    }

    fun shareText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val normalized = if (
            trimmed.startsWith("http://") ||
            trimmed.startsWith("https://") ||
            trimmed.startsWith("spotify:")
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun spotifyLinkForTrack(title: String, artist: String, savedLink: String = ""): String {
        val trimmed = savedLink.trim()
        if (trimmed.contains("spotify.com", ignoreCase = true) || trimmed.startsWith("spotify:", ignoreCase = true)) {
            return trimmed
        }
        val query = "$title $artist".trim()
        return "https://open.spotify.com/search/${encodeUrlParam(query)}"
    }

    fun youtubeLinkForTrack(title: String, artist: String, savedLink: String = ""): String {
        val trimmed = savedLink.trim()
        if (trimmed.contains("youtube.com", ignoreCase = true) || trimmed.contains("youtu.be", ignoreCase = true)) {
            return trimmed
        }
        val query = "$title $artist official audio".trim()
        return "https://www.youtube.com/results?search_query=${encodeUrlParam(query)}"
    }

    fun youtubeMusicLinkForTrack(title: String, artist: String): String {
        val query = "$title $artist".trim()
        return "https://music.youtube.com/search?q=${encodeUrlParam(query)}"
    }

    private val YOUTUBE_ID_REGEX = Regex("""^[A-Za-z0-9_-]{11}$""")

    fun extractYouTubeVideoId(url: String?): String? {
        val raw = url?.trim().orEmpty()
        if (raw.isBlank()) return null
        if (YOUTUBE_ID_REGEX.matches(raw)) return raw
        val normalized = if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
            raw
        } else {
            "https://$raw"
        }
        val uri = runCatching { java.net.URI(normalized) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ROOT)?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val path = uri.path.orEmpty()
        val candidate = when {
            host == "youtu.be" -> path.trim('/').substringBefore('/').takeIf { it.isNotBlank() }
            host == "youtube.com" || host == "music.youtube.com" || host == "youtube-nocookie.com" -> {
                val queryId = uri.rawQuery
                    ?.split('&')
                    ?.mapNotNull { pair ->
                        val idx = pair.indexOf('=')
                        if (idx > 0) pair.substring(0, idx) to pair.substring(idx + 1) else null
                    }
                    ?.firstOrNull { it.first == "v" }
                    ?.second
                when {
                    !queryId.isNullOrBlank() -> queryId
                    path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
                    path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
                    path.startsWith("/live/") -> path.removePrefix("/live/").substringBefore('/')
                    else -> null
                }
            }
            else -> null
        }?.trim()
        return candidate?.takeIf { YOUTUBE_ID_REGEX.matches(it) }
    }

    fun youtubeTrailerLink(movieTitle: String): String =
        "https://www.youtube.com/results?search_query=${encodeUrlParam("$movieTitle official trailer")}"

    fun youtubeChartsUrl(): String = "https://charts.youtube.com/"

    fun spotifyChartsUrl(): String = "https://open.spotify.com/playlist/37i9dQZEVXbMDoHDwVN2tF"

    fun spotifyProfileUrl(accountOrUrl: String): String {
        val clean = accountOrUrl.trim()
        if (clean.isBlank()) return "https://open.spotify.com/"
        if (clean.startsWith("http://") || clean.startsWith("https://") || clean.startsWith("spotify:")) {
            return clean
        }
        return if (clean.startsWith("open.spotify.com")) "https://$clean"
        else "https://open.spotify.com/search/${encodeUrlParam(clean.removePrefix("@"))}"
    }

    fun youtubeChannelUrl(accountOrUrl: String): String {
        val clean = accountOrUrl.trim()
        if (clean.isBlank()) return "https://music.youtube.com/"
        if (clean.startsWith("http://") || clean.startsWith("https://")) {
            return clean
        }
        if (clean.startsWith("youtube.com") || clean.startsWith("www.youtube.com") || clean.startsWith("music.youtube.com")) {
            return "https://$clean"
        }
        val handle = clean.removePrefix("@")
        return "https://www.youtube.com/@${encodeUrlParam(handle)}"
    }

    fun formatSoundtripShareText(crewName: String, tracks: List<JamTrackEntity>): String {
        val lines = tracks.mapIndexed { idx, t ->
            val artistPart = if (t.artist.isNotBlank()) " — ${t.artist}" else ""
            val spotify = spotifyLinkForTrack(t.title, t.artist, t.linkUrl)
            val youtube = youtubeLinkForTrack(t.title, t.artist, t.linkUrl)
            "${idx + 1}. ${t.title}$artistPart (by ${t.addedBy})\n   Spotify: $spotify\n   YouTube: $youtube"
        }.joinToString("\n\n")
        return "🎶 $crewName Soundtrip Playlist:\n\n$lines"
    }

    fun formatSoundtripChatSummary(crewName: String, tracks: List<JamTrackEntity>): String {
        val top = tracks.take(6).mapIndexed { idx, t ->
            val artistPart = if (t.artist.isNotBlank()) " — ${t.artist}" else ""
            "${idx + 1}. ${t.title}$artistPart (${t.mood})"
        }.joinToString("\n")
        val extra = if (tracks.size > 6) "\n+${tracks.size - 6} more in Soundtrip!" else ""
        return "🎧 $crewName Soundtrip Playlist (${tracks.size} songs):\n$top$extra".take(980)
    }

    fun formatMusicTasteText(
        name: String,
        emoji: String,
        settings: com.example.data.prefs.CrewSettings
    ): String = buildString {
        append("$emoji $name's Music Taste\n")
        if (settings.favoriteGenres.isNotBlank()) {
            append("🎵 Vibes: ${settings.favoriteGenres}\n")
        }
        if (settings.favoriteArtists.isNotBlank()) {
            append("⭐ Top Artists: ${settings.favoriteArtists}\n")
        }
        if (settings.signatureAnthem.isNotBlank()) {
            append("🔥 On Repeat: ${settings.signatureAnthem}\n")
        }
        if (settings.spotifyAccount.isNotBlank()) {
            append("🟢 Spotify: ${spotifyProfileUrl(settings.spotifyAccount)}\n")
        }
        if (settings.youtubeAccount.isNotBlank()) {
            append("🔴 YouTube: ${youtubeChannelUrl(settings.youtubeAccount)}")
        }
    }.trim().take(980)

    fun formatFullCrewRecap(state: CrewPinUiState): String = buildString {
        append("✨ ${state.settings.crewName} — CrewPin Recap\n\n")
        append("👥 Members: ${state.memberNames.joinToString(", ")}\n")
        append("📸 Memories: ${state.memories.size} • 💬 Quotes: ${state.quotes.size} • 🎵 Songs: ${state.jamTracks.size} • 🎬 Movies: ${state.movies.size}\n\n")
        if (state.quotes.isNotEmpty()) {
            val topQuote = state.quotes.first()
            append("🏆 Top Quote: \"${topQuote.quoteText}\" — ${topQuote.speakerName}\n\n")
        }
        if (state.jamTracks.isNotEmpty()) {
            append("🎧 Soundtrip Favorites:\n")
            state.jamTracks.take(4).forEachIndexed { idx, t ->
                append("  ${idx + 1}. ${t.title} — ${t.artist}\n")
            }
            append("\n")
        }
        if (state.awards.isNotEmpty()) {
            append("🥇 Crew Awards:\n")
            state.awards.forEach { a ->
                append("  ${a.emoji} ${a.title}: ${a.winnerName} (${a.statLabel})\n")
            }
        }
    }.trim()

    fun openInMaps(context: Context, lat: Double?, lng: Double?, label: String) {
        val uri = if (lat != null && lng != null) {
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        } else {
            Uri.parse("geo:0,0?q=${Uri.encode(label)}")
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }.onFailure {
            val webUrl = if (lat != null && lng != null) {
                "https://maps.google.com/?q=$lat,$lng"
            } else {
                "https://maps.google.com/?q=${Uri.encode(label)}"
            }
            openExternalUrl(context, webUrl)
        }
    }

    fun openDirections(context: Context, lat: Double?, lng: Double?, label: String) {
        val navUri = if (lat != null && lng != null) {
            Uri.parse("google.navigation:q=$lat,$lng")
        } else {
            Uri.parse("google.navigation:q=${Uri.encode(label)}")
        }
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, navUri))
        }.onFailure {
            val webUrl = if (lat != null && lng != null) {
                "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng"
            } else {
                "https://www.google.com/maps/dir/?api=1&destination=${Uri.encode(label)}"
            }
            openExternalUrl(context, webUrl)
        }
    }

    fun mapsShareLink(lat: Double?, lng: Double?, label: String): String {
        return if (lat != null && lng != null) {
            "https://maps.google.com/?q=${String.format("%.5f", lat)},${String.format("%.5f", lng)}"
        } else {
            "https://maps.google.com/?q=${Uri.encode(label)}"
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.minByOrNull { it.accuracy }
        }.getOrNull()
    }

    /**
     * Maps real GPS coordinates into stable 0.14..0.86 canvas coordinates relative to a base point,
     * or falls back to a deterministic hash of a label so saved pins stay separated on the map.
     */
    fun projectToMap(lat: Double?, lng: Double?, seed: String): Pair<Float, Float> {
        if (lat != null && lng != null) {
            val fx = ((abs(lng * 1000.0) % 70.0) / 100.0 + 0.15).toFloat()
            val fy = ((abs(lat * 1000.0) % 68.0) / 100.0 + 0.16).toFloat()
            return fx to fy
        }
        val h = abs(seed.hashCode())
        val x = 0.16f + ((h % 68) / 100f)
        val y = 0.18f + (((h / 97) % 64) / 100f)
        return x to y
    }
}
