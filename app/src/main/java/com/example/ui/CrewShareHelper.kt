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
import kotlin.math.abs

object CrewShareHelper {

    private fun encodeUrlParam(text: String): String =
        URLEncoder.encode(text.trim(), "UTF-8").replace("+", "%20")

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

    fun youtubeTrailerLink(movieTitle: String): String =
        "https://www.youtube.com/results?search_query=${encodeUrlParam("$movieTitle official trailer")}"

    fun formatSoundtripShareText(crewName: String, tracks: List<JamTrackEntity>): String {
        val lines = tracks.mapIndexed { idx, t ->
            val artistPart = if (t.artist.isNotBlank()) " — ${t.artist}" else ""
            val spotify = spotifyLinkForTrack(t.title, t.artist, t.linkUrl)
            val youtube = youtubeLinkForTrack(t.title, t.artist, t.linkUrl)
            "${idx + 1}. ${t.title}$artistPart (by ${t.addedBy})\n   Spotify: $spotify\n   YouTube: $youtube"
        }.joinToString("\n\n")
        return "🎶 $crewName Soundtrip Playlist:\n\n$lines"
    }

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
