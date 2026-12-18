package com.example.data.prefs

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Currency
import java.util.Locale

private val Context.crewDataStore: DataStore<Preferences> by preferencesDataStore(name = "crewpin_prefs")

enum class CrewPetKind(
    val displayName: String,
    val speciesLabel: String,
    val emoji: String,
    val vibeLine: String
) {
    CAT("Mochi", "Cat", "🐱", "Purring along to the crew Soundtrip!"),
    DOG("Biscuit", "Dog", "🐶", "Tail wagging whenever the crew hangs out!"),
    BUNNY("Boba", "Bunny", "🐰", "Hopping over to check the latest pins!"),
    BEAR("Coco", "Bear", "🐻", "Keeping your inside jokes warm and safe!")
}

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class PresenceStatus(
    val label: String,
    val emoji: String,
    val hint: String
) {
    ONLINE("Online", "🟢", "Active & down to chat"),
    STUDYING("Studying", "📚", "Heads down studying"),
    BUSY("Busy", "⛔", "Occupied / DND"),
    SLEEPING("Sleeping", "😴", "Zzz… catch me later"),
    CHILLING("Chilling", "🛋️", "Relaxing & vibing"),
    WORKING("Working", "💻", "In work mode"),
    GAMING("Gaming", "🎮", "In a game"),
    EATING("Eating", "🍜", "Grabbing food"),
    OFFLINE("Offline", "⚫", "Away / Offline")
}

data class CrewSettings(
    val crewName: String = "My Crew",
    val myName: String = "You",
    val myEmoji: String = "😎",
    val profilePhotoUri: String = "",
    val bio: String = "",
    val statusLine: String = "Down to hang!",
    val presenceStatus: PresenceStatus = PresenceStatus.ONLINE,
    val noteBubble: String = "",
    val currencySymbol: String = defaultCurrencySymbol(),
    val inviteCode: String = "CREW-101",
    val petKind: CrewPetKind = CrewPetKind.CAT,
    val showBeginnerGuide: Boolean = true,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val preferredHitsRegion: String = "us",
    val compactCards: Boolean = false,
    val spotifyAccount: String = "",
    val youtubeAccount: String = "",
    val favoriteGenres: String = "Pop, R&B, Chill",
    val favoriteArtists: String = "",
    val signatureAnthem: String = ""
)

private fun defaultCurrencySymbol(): String {
    return runCatching {
        Currency.getInstance(Locale.getDefault()).symbol
    }.getOrNull()?.takeIf { it.length <= 2 } ?: "$"
}

class CrewPreferencesRepository(private val context: Context) {
    private object Keys {
        val CREW_NAME = stringPreferencesKey("crew_name")
        val MY_NAME = stringPreferencesKey("my_name")
        val MY_EMOJI = stringPreferencesKey("my_emoji")
        val PROFILE_PHOTO_URI = stringPreferencesKey("profile_photo_uri")
        val BIO = stringPreferencesKey("account_bio")
        val STATUS_LINE = stringPreferencesKey("account_status_line")
        val PRESENCE_STATUS = stringPreferencesKey("presence_status")
        val NOTE_BUBBLE = stringPreferencesKey("presence_note_bubble")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val INVITE_CODE = stringPreferencesKey("invite_code")
        val PET_KIND = stringPreferencesKey("pet_kind")
        val SHOW_BEGINNER_GUIDE = booleanPreferencesKey("show_beginner_guide")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val PREFERRED_HITS_REGION = stringPreferencesKey("preferred_hits_region")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
        val SPOTIFY_ACCOUNT = stringPreferencesKey("spotify_account")
        val YOUTUBE_ACCOUNT = stringPreferencesKey("youtube_account")
        val FAVORITE_GENRES = stringPreferencesKey("favorite_genres")
        val FAVORITE_ARTISTS = stringPreferencesKey("favorite_artists")
        val SIGNATURE_ANTHEM = stringPreferencesKey("signature_anthem")
    }

    val settings: Flow<CrewSettings> = context.crewDataStore.data.map { prefs ->
        val petName = prefs[Keys.PET_KIND]
        val pet = CrewPetKind.entries.firstOrNull { it.name == petName } ?: CrewPetKind.CAT
        val themeName = prefs[Keys.THEME_MODE]
        val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM
        val presenceName = prefs[Keys.PRESENCE_STATUS]
        val presence = PresenceStatus.entries.firstOrNull { it.name == presenceName } ?: PresenceStatus.ONLINE
        CrewSettings(
            crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
            myName = prefs[Keys.MY_NAME] ?: "You",
            myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
            profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI] ?: "",
            bio = prefs[Keys.BIO] ?: "",
            statusLine = prefs[Keys.STATUS_LINE] ?: "Down to hang!",
            presenceStatus = presence,
            noteBubble = prefs[Keys.NOTE_BUBBLE] ?: "",
            currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
            inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
            petKind = pet,
            showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: true,
            themeMode = theme,
            preferredHitsRegion = prefs[Keys.PREFERRED_HITS_REGION] ?: "us",
            compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
            spotifyAccount = prefs[Keys.SPOTIFY_ACCOUNT] ?: "",
            youtubeAccount = prefs[Keys.YOUTUBE_ACCOUNT] ?: "",
            favoriteGenres = prefs[Keys.FAVORITE_GENRES] ?: "Pop, R&B, Chill",
            favoriteArtists = prefs[Keys.FAVORITE_ARTISTS] ?: "",
            signatureAnthem = prefs[Keys.SIGNATURE_ANTHEM] ?: ""
        )
    }

    suspend fun setPetKind(petKind: CrewPetKind) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PET_KIND] = petKind.name
        }
    }

    suspend fun setShowBeginnerGuide(show: Boolean) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.SHOW_BEGINNER_GUIDE] = show
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setPreferredHitsRegion(regionCode: String) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_HITS_REGION] = regionCode.lowercase().takeIf { it.length == 2 } ?: "us"
        }
    }

    suspend fun setCompactCards(compact: Boolean) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.COMPACT_CARDS] = compact
        }
    }

    suspend fun updateAccountExtras(
        profilePhotoUri: String,
        bio: String,
        statusLine: String
    ) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PROFILE_PHOTO_URI] = profilePhotoUri.trim()
            prefs[Keys.BIO] = bio.trim().take(160)
            prefs[Keys.STATUS_LINE] = statusLine.trim().ifBlank { "Down to hang!" }.take(60)
        }
    }

    suspend fun setPresenceStatus(status: PresenceStatus, noteBubble: String) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PRESENCE_STATUS] = status.name
            prefs[Keys.NOTE_BUBBLE] = noteBubble.trim().take(120)
        }
    }

    suspend fun persistProfileAvatarFromPicker(sourceUriString: String): String = withContext(Dispatchers.IO) {
        val trimmed = sourceUriString.trim()
        if (trimmed.isBlank()) return@withContext ""
        if (trimmed.startsWith("file://")) return@withContext trimmed
        val uri = Uri.parse(trimmed)
        val destFile = File(context.filesDir, "crewpin_profile_avatar.jpg")
        val copied = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } != null
        }.getOrDefault(false)
        if (copied && destFile.exists() && destFile.length() > 0L) {
            // Append timestamp query so Coil refreshes the updated file cleanly
            "${Uri.fromFile(destFile)}?v=${System.currentTimeMillis()}"
        } else {
            trimmed
        }
    }

    suspend fun clearProfileAvatar() = withContext(Dispatchers.IO) {
        runCatching { File(context.filesDir, "crewpin_profile_avatar.jpg").delete() }
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PROFILE_PHOTO_URI] = ""
        }
    }

    suspend fun updateMusicProfile(
        spotifyAccount: String,
        youtubeAccount: String,
        favoriteGenres: String,
        favoriteArtists: String,
        signatureAnthem: String
    ) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.SPOTIFY_ACCOUNT] = spotifyAccount.trim()
            prefs[Keys.YOUTUBE_ACCOUNT] = youtubeAccount.trim()
            prefs[Keys.FAVORITE_GENRES] = favoriteGenres.trim()
            prefs[Keys.FAVORITE_ARTISTS] = favoriteArtists.trim()
            prefs[Keys.SIGNATURE_ANTHEM] = signatureAnthem.trim()
        }
    }

    suspend fun update(transform: (CrewSettings) -> CrewSettings) {
        context.crewDataStore.edit { prefs ->
            val petName = prefs[Keys.PET_KIND]
            val pet = CrewPetKind.entries.firstOrNull { it.name == petName } ?: CrewPetKind.CAT
            val themeName = prefs[Keys.THEME_MODE]
            val theme = AppThemeMode.entries.firstOrNull { it.name == themeName } ?: AppThemeMode.SYSTEM
            val presenceName = prefs[Keys.PRESENCE_STATUS]
            val presence = PresenceStatus.entries.firstOrNull { it.name == presenceName } ?: PresenceStatus.ONLINE
            val current = CrewSettings(
                crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
                myName = prefs[Keys.MY_NAME] ?: "You",
                myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
                profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI] ?: "",
                bio = prefs[Keys.BIO] ?: "",
                statusLine = prefs[Keys.STATUS_LINE] ?: "Down to hang!",
                presenceStatus = presence,
                noteBubble = prefs[Keys.NOTE_BUBBLE] ?: "",
                currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
                inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
                petKind = pet,
                showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: true,
                themeMode = theme,
                preferredHitsRegion = prefs[Keys.PREFERRED_HITS_REGION] ?: "us",
                compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
                spotifyAccount = prefs[Keys.SPOTIFY_ACCOUNT] ?: "",
                youtubeAccount = prefs[Keys.YOUTUBE_ACCOUNT] ?: "",
                favoriteGenres = prefs[Keys.FAVORITE_GENRES] ?: "Pop, R&B, Chill",
                favoriteArtists = prefs[Keys.FAVORITE_ARTISTS] ?: "",
                signatureAnthem = prefs[Keys.SIGNATURE_ANTHEM] ?: ""
            )
            val next = transform(current)
            prefs[Keys.CREW_NAME] = next.crewName
            prefs[Keys.MY_NAME] = next.myName
            prefs[Keys.MY_EMOJI] = next.myEmoji
            prefs[Keys.PROFILE_PHOTO_URI] = next.profilePhotoUri
            prefs[Keys.BIO] = next.bio
            prefs[Keys.STATUS_LINE] = next.statusLine
            prefs[Keys.PRESENCE_STATUS] = next.presenceStatus.name
            prefs[Keys.NOTE_BUBBLE] = next.noteBubble
            prefs[Keys.CURRENCY] = next.currencySymbol
            prefs[Keys.INVITE_CODE] = next.inviteCode
            prefs[Keys.PET_KIND] = next.petKind.name
            prefs[Keys.SHOW_BEGINNER_GUIDE] = next.showBeginnerGuide
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.PREFERRED_HITS_REGION] = next.preferredHitsRegion
            prefs[Keys.COMPACT_CARDS] = next.compactCards
            prefs[Keys.SPOTIFY_ACCOUNT] = next.spotifyAccount
            prefs[Keys.YOUTUBE_ACCOUNT] = next.youtubeAccount
            prefs[Keys.FAVORITE_GENRES] = next.favoriteGenres
            prefs[Keys.FAVORITE_ARTISTS] = next.favoriteArtists
            prefs[Keys.SIGNATURE_ANTHEM] = next.signatureAnthem
        }
    }
}
