package com.example.data.prefs

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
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

enum class AppBackgroundStyle(
    val label: String,
    val swatchHex: Long,
    val accentHex: Long,
    val isDark: Boolean
) {
    AUTO("Auto", 0xFF282828, 0xFF1DB954, true),
    SPOTIFY_DARK("Charcoal", 0xFF121212, 0xFF1DB954, true),
    PURE_BLACK("AMOLED", 0xFF000000, 0xFFFF6B4A, true),
    OCEAN_SLATE("Ocean", 0xFF0C1520, 0xFF38BDF8, true),
    COZY_DUSK("Warm Dark", 0xFF18151C, 0xFFEC7A5C, true),
    WARM_PAPER("Paper", 0xFFF7F4EE, 0xFFC94A2F, false),
    CLEAN_WHITE("White", 0xFFFFFFFF, 0xFF16A34A, false),
    MATCHA_LIGHT("Matcha", 0xFFF1F5EF, 0xFF2F6F4E, false),
    SOFT_ROSE("Blush", 0xFFFBF3F5, 0xFFC8436A, false)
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
    LISTENING("Listening", "🎧", "Jamming out"),
    OFFLINE("Offline", "⚫", "Away / Offline")
}

data class CrewSettings(
    val crewName: String = "My Crew",
    val myName: String = "You",
    val myUsername: String = "",
    val myGender: String = "",
    val myShowGender: Boolean = false,
    val myEmoji: String = "😎",
    val profilePhotoUri: String = "",
    val defaultAvatarChoice: String = "",
    val bio: String = "",
    val statusLine: String = "Down to hang!",
    val presenceStatus: PresenceStatus = PresenceStatus.ONLINE,
    val noteBubble: String = "",
    val currencySymbol: String = defaultCurrencySymbol(),
    val inviteCode: String = "CREW-101",
    val petKind: CrewPetKind = CrewPetKind.CAT,
    val showBeginnerGuide: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.SPOTIFY_DARK,
    val uiScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val chatBgPreset: Int = 0,
    val preferredHitsRegion: String = "us",
    val compactCards: Boolean = false,
    val spotifyAccount: String = "",
    val youtubeAccount: String = "",
    val favoriteGenres: String = "Pop, R&B, Chill",
    val favoriteArtists: String = "",
    val signatureAnthem: String = "",
    val navOrderCsv: String = "crew_chat,crew_map,crew_hangout,crew_vault,crew_roster",
    val startRoute: String = "crew_chat",
    val showNavLabels: Boolean = true,
    val hiddenNavRoutesCsv: String = "",
    val accentColorIndex: Int = 0,
    val isSunny: Boolean = true,
    val transitionMode: String = "ripple",
    val welcomeBannerShown: Boolean = false,
    val themePicked: Boolean = false,
    val streakCount: Int = 0,
    val lastCheckInDay: String = "",
    val bingoCheckedCsv: String = "",
    val lastReadChatMsByCrewCsv: String = "",
    val lastSeenMapMsByCrewCsv: String = "",
    val lastSeenBillsMsByCrewCsv: String = "",
    val mutedCrewIdsCsv: String = "",
    val chatThemeByCrewCsv: String = ""
)

fun parseCrewTimestampMap(csv: String): Map<String, Long> {
    if (csv.isBlank()) return emptyMap()
    val out = linkedMapOf<String, Long>()
    csv.split(';').forEach { entry ->
        val sep = entry.indexOf('=')
        if (sep > 0 && sep < entry.lastIndex) {
            val key = entry.substring(0, sep).trim()
            val value = entry.substring(sep + 1).trim().toLongOrNull()
            if (key.isNotBlank() && value != null && value >= 0L) {
                out[key] = value
            }
        }
    }
    return out
}

fun formatCrewTimestampMap(map: Map<String, Long>): String =
    map.entries
        .filter { it.key.isNotBlank() && it.value >= 0L }
        .joinToString(";") { "${it.key}=${it.value}" }

fun parseMutedCrewIds(csv: String): Set<String> =
    csv.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()

fun formatMutedCrewIds(ids: Set<String>): String =
    ids.map { it.trim() }.filter { it.isNotBlank() }.sorted().joinToString(",")

fun countUnreadAfterWatermark(timestamps: List<Long>, lastReadMs: Long): Int =
    timestamps.count { it > lastReadMs }

private fun defaultCurrencySymbol(): String {
    return runCatching {
        Currency.getInstance(Locale.getDefault()).symbol
    }.getOrNull()?.takeIf { it.length <= 2 } ?: "$"
}

class CrewPreferencesRepository(private val context: Context) {
    private val syncPrefs = context.getSharedPreferences("crewpin_theme_sync", Context.MODE_PRIVATE)

    fun getIsSunnySync(): Boolean = syncPrefs.getBoolean("is_sunny", true)
    fun getTransitionModeSync(): String = syncPrefs.getString("transition_mode", "ripple") ?: "ripple"
    fun getWelcomeBannerShownSync(): Boolean = syncPrefs.getBoolean("welcome_banner_shown", false)
    fun getThemePickedSync(): Boolean = syncPrefs.getBoolean("theme_picked", false)

    fun initialSettingsSync(): CrewSettings = CrewSettings(
        isSunny = getIsSunnySync(),
        transitionMode = getTransitionModeSync(),
        welcomeBannerShown = getWelcomeBannerShownSync(),
        themePicked = getThemePickedSync()
    )

    private object Keys {
        val CREW_NAME = stringPreferencesKey("crew_name")
        val MY_NAME = stringPreferencesKey("my_name")
        val MY_USERNAME = stringPreferencesKey("my_username")
        val MY_GENDER = stringPreferencesKey("my_gender")
        val MY_SHOW_GENDER = booleanPreferencesKey("my_show_gender")
        val MY_EMOJI = stringPreferencesKey("my_emoji")
        val PROFILE_PHOTO_URI = stringPreferencesKey("profile_photo_uri")
        val DEFAULT_AVATAR_CHOICE = stringPreferencesKey("default_avatar_choice")
        val BIO = stringPreferencesKey("account_bio")
        val STATUS_LINE = stringPreferencesKey("account_status_line")
        val PRESENCE_STATUS = stringPreferencesKey("presence_status")
        val NOTE_BUBBLE = stringPreferencesKey("presence_note_bubble")
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val INVITE_CODE = stringPreferencesKey("invite_code")
        val PET_KIND = stringPreferencesKey("pet_kind")
        val SHOW_BEGINNER_GUIDE = booleanPreferencesKey("show_beginner_guide")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val BACKGROUND_STYLE = stringPreferencesKey("app_background_style")
        val UI_SCALE = floatPreferencesKey("app_ui_scale")
        val FONT_SCALE = floatPreferencesKey("app_font_scale")
        val CHAT_BG_PRESET = intPreferencesKey("chat_bg_preset")
        val PREFERRED_HITS_REGION = stringPreferencesKey("preferred_hits_region")
        val COMPACT_CARDS = booleanPreferencesKey("compact_cards")
        val SPOTIFY_ACCOUNT = stringPreferencesKey("spotify_account")
        val YOUTUBE_ACCOUNT = stringPreferencesKey("youtube_account")
        val FAVORITE_GENRES = stringPreferencesKey("favorite_genres")
        val FAVORITE_ARTISTS = stringPreferencesKey("favorite_artists")
        val SIGNATURE_ANTHEM = stringPreferencesKey("signature_anthem")
        val NAV_ORDER_CSV = stringPreferencesKey("nav_order_csv")
        val START_ROUTE = stringPreferencesKey("nav_start_route")
        val SHOW_NAV_LABELS = booleanPreferencesKey("show_nav_labels")
        val HIDDEN_NAV_ROUTES_CSV = stringPreferencesKey("hidden_nav_routes_csv")
        val ACCENT_COLOR_INDEX = intPreferencesKey("accent_color_index")
        val STREAK_COUNT = intPreferencesKey("crew_streak_count")
        val LAST_CHECK_IN_DAY = stringPreferencesKey("crew_last_check_in_day")
        val BINGO_CHECKED_CSV = stringPreferencesKey("crew_bingo_checked_csv")
        val SPOTIFY_ACCESS_TOKEN = stringPreferencesKey("spotify_oauth_access_token")
        val SPOTIFY_REFRESH_TOKEN = stringPreferencesKey("spotify_oauth_refresh_token")
        val SPOTIFY_EXPIRES_AT_MS = longPreferencesKey("spotify_oauth_expires_at_ms")
        val SPOTIFY_USER_ID = stringPreferencesKey("spotify_oauth_user_id")
        val SPOTIFY_DISPLAY_NAME = stringPreferencesKey("spotify_oauth_display_name")
        val SPOTIFY_PROFILE_URL = stringPreferencesKey("spotify_oauth_profile_url")
        val SPOTIFY_PKCE_VERIFIER = stringPreferencesKey("spotify_pkce_verifier")
        val SPOTIFY_PKCE_STATE = stringPreferencesKey("spotify_pkce_state")
        val SPOTIFY_AUTO_STREAM_SYNC = booleanPreferencesKey("spotify_auto_stream_sync")
        val IS_SUNNY = booleanPreferencesKey("is_sunny_theme")
        val TRANSITION_MODE = stringPreferencesKey("app_transition_mode")
        val WELCOME_BANNER_SHOWN = booleanPreferencesKey("welcome_banner_shown")
        val THEME_PICKED = booleanPreferencesKey("theme_picked")
        val LAST_READ_CHAT_BY_CREW_CSV = stringPreferencesKey("last_read_chat_ms_by_crew_csv")
        val LAST_SEEN_MAP_BY_CREW_CSV = stringPreferencesKey("last_seen_map_ms_by_crew_csv")
        val LAST_SEEN_BILLS_BY_CREW_CSV = stringPreferencesKey("last_seen_bills_ms_by_crew_csv")
        val MUTED_CREW_IDS_CSV = stringPreferencesKey("muted_crew_ids_csv")
        val CHAT_THEME_BY_CREW_CSV = stringPreferencesKey("chat_theme_by_crew_csv")
    }

    val settings: Flow<CrewSettings> = context.crewDataStore.data.map { prefs ->
        val pet = CrewPetKind.entries.firstOrNull { it.name == prefs[Keys.PET_KIND] } ?: CrewPetKind.CAT
        val theme = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.DARK
        val bgStyle = AppBackgroundStyle.entries.firstOrNull { it.name == prefs[Keys.BACKGROUND_STYLE] }
            ?: AppBackgroundStyle.SPOTIFY_DARK
        val presence = PresenceStatus.entries.firstOrNull { it.name == prefs[Keys.PRESENCE_STATUS] }
            ?: PresenceStatus.ONLINE
        CrewSettings(
            crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
            myName = prefs[Keys.MY_NAME] ?: "You",
            myUsername = prefs[Keys.MY_USERNAME] ?: "",
            myGender = prefs[Keys.MY_GENDER] ?: "",
            myShowGender = prefs[Keys.MY_SHOW_GENDER] ?: false,
            myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
            profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI] ?: "",
            defaultAvatarChoice = prefs[Keys.DEFAULT_AVATAR_CHOICE] ?: "",
            bio = prefs[Keys.BIO] ?: "",
            statusLine = prefs[Keys.STATUS_LINE] ?: "Down to hang!",
            presenceStatus = presence,
            noteBubble = prefs[Keys.NOTE_BUBBLE] ?: "",
            currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
            inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
            petKind = pet,
            showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: false,
            themeMode = theme,
            backgroundStyle = bgStyle,
            uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.84f, 1.20f),
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.86f, 1.22f),
            chatBgPreset = (prefs[Keys.CHAT_BG_PRESET] ?: 0).coerceIn(0, 5),
            preferredHitsRegion = prefs[Keys.PREFERRED_HITS_REGION] ?: "us",
            compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
            spotifyAccount = prefs[Keys.SPOTIFY_ACCOUNT] ?: "",
            youtubeAccount = prefs[Keys.YOUTUBE_ACCOUNT] ?: "",
            favoriteGenres = prefs[Keys.FAVORITE_GENRES] ?: "Pop, R&B, Chill",
            favoriteArtists = prefs[Keys.FAVORITE_ARTISTS] ?: "",
            signatureAnthem = prefs[Keys.SIGNATURE_ANTHEM] ?: "",
            navOrderCsv = prefs[Keys.NAV_ORDER_CSV] ?: "crew_chat,crew_map,crew_hangout,crew_vault,crew_roster",
            startRoute = prefs[Keys.START_ROUTE] ?: "crew_chat",
            showNavLabels = prefs[Keys.SHOW_NAV_LABELS] ?: true,
            hiddenNavRoutesCsv = prefs[Keys.HIDDEN_NAV_ROUTES_CSV] ?: "",
            accentColorIndex = (prefs[Keys.ACCENT_COLOR_INDEX] ?: 0).coerceIn(0, 5),
            isSunny = prefs[Keys.IS_SUNNY] ?: getIsSunnySync(),
            transitionMode = prefs[Keys.TRANSITION_MODE] ?: getTransitionModeSync(),
            welcomeBannerShown = prefs[Keys.WELCOME_BANNER_SHOWN] ?: getWelcomeBannerShownSync(),
            themePicked = prefs[Keys.THEME_PICKED] ?: getThemePickedSync(),
            streakCount = (prefs[Keys.STREAK_COUNT] ?: 0).coerceAtLeast(0),
            lastCheckInDay = prefs[Keys.LAST_CHECK_IN_DAY] ?: "",
            bingoCheckedCsv = prefs[Keys.BINGO_CHECKED_CSV] ?: "",
            lastReadChatMsByCrewCsv = prefs[Keys.LAST_READ_CHAT_BY_CREW_CSV] ?: "",
            lastSeenMapMsByCrewCsv = prefs[Keys.LAST_SEEN_MAP_BY_CREW_CSV] ?: "",
            lastSeenBillsMsByCrewCsv = prefs[Keys.LAST_SEEN_BILLS_BY_CREW_CSV] ?: "",
            mutedCrewIdsCsv = prefs[Keys.MUTED_CREW_IDS_CSV] ?: "",
            chatThemeByCrewCsv = prefs[Keys.CHAT_THEME_BY_CREW_CSV] ?: ""
        )
    }

    suspend fun setIsSunny(isSunny: Boolean) {
        syncPrefs.edit().putBoolean("is_sunny", isSunny).apply()
        context.crewDataStore.edit { prefs ->
            prefs[Keys.IS_SUNNY] = isSunny
        }
    }

    suspend fun setTransitionMode(mode: String) {
        val clean = if (mode.equals("fade", ignoreCase = true)) "fade" else "ripple"
        syncPrefs.edit().putString("transition_mode", clean).apply()
        context.crewDataStore.edit { prefs ->
            prefs[Keys.TRANSITION_MODE] = clean
        }
    }

    suspend fun setWelcomeBannerShown(shown: Boolean) {
        syncPrefs.edit().putBoolean("welcome_banner_shown", shown).apply()
        context.crewDataStore.edit { prefs ->
            prefs[Keys.WELCOME_BANNER_SHOWN] = shown
        }
    }

    suspend fun setThemePicked(picked: Boolean) {
        syncPrefs.edit().putBoolean("theme_picked", picked).apply()
        context.crewDataStore.edit { prefs ->
            prefs[Keys.THEME_PICKED] = picked
        }
    }

    suspend fun setPetKind(petKind: CrewPetKind) {
        context.crewDataStore.edit { it[Keys.PET_KIND] = petKind.name }
    }

    suspend fun setShowBeginnerGuide(show: Boolean) {
        context.crewDataStore.edit { it[Keys.SHOW_BEGINNER_GUIDE] = show }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.crewDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBackgroundStyle(style: AppBackgroundStyle) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_STYLE] = style.name
            if (style != AppBackgroundStyle.AUTO) {
                prefs[Keys.THEME_MODE] = if (style.isDark) AppThemeMode.DARK.name else AppThemeMode.LIGHT.name
            }
        }
    }

    suspend fun setUiScale(scale: Float) {
        context.crewDataStore.edit { it[Keys.UI_SCALE] = scale.coerceIn(0.84f, 1.20f) }
    }

    suspend fun setFontScale(scale: Float) {
        context.crewDataStore.edit { it[Keys.FONT_SCALE] = scale.coerceIn(0.86f, 1.22f) }
    }

    suspend fun setChatBgPreset(preset: Int) {
        context.crewDataStore.edit { it[Keys.CHAT_BG_PRESET] = preset.coerceIn(0, 5) }
    }

    suspend fun setPreferredHitsRegion(regionCode: String) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_HITS_REGION] = regionCode.lowercase().takeIf { it.length == 2 } ?: "us"
        }
    }

    suspend fun setCompactCards(compact: Boolean) {
        context.crewDataStore.edit { it[Keys.COMPACT_CARDS] = compact }
    }

    suspend fun setNavigationPrefs(
        navOrderCsv: String,
        startRoute: String,
        showNavLabels: Boolean,
        hiddenNavRoutesCsv: String
    ) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.NAV_ORDER_CSV] = navOrderCsv
            prefs[Keys.START_ROUTE] = startRoute
            prefs[Keys.SHOW_NAV_LABELS] = showNavLabels
            prefs[Keys.HIDDEN_NAV_ROUTES_CSV] = hiddenNavRoutesCsv
        }
    }

    suspend fun setAccentColorIndex(index: Int) {
        context.crewDataStore.edit { it[Keys.ACCENT_COLOR_INDEX] = index.coerceIn(0, 5) }
    }

    suspend fun setStreakState(streakCount: Int, lastCheckInDay: String) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.STREAK_COUNT] = streakCount.coerceAtLeast(0)
            prefs[Keys.LAST_CHECK_IN_DAY] = lastCheckInDay
        }
    }

    suspend fun setBingoCheckedCsv(csv: String) {
        context.crewDataStore.edit { it[Keys.BINGO_CHECKED_CSV] = csv }
    }

    suspend fun markCrewChatRead(crewId: String, timestampMs: Long) {
        val cleanCrew = crewId.trim()
        if (cleanCrew.isBlank()) return
        context.crewDataStore.edit { prefs ->
            val current = parseCrewTimestampMap(prefs[Keys.LAST_READ_CHAT_BY_CREW_CSV] ?: "").toMutableMap()
            val prev = current[cleanCrew] ?: 0L
            current[cleanCrew] = maxOf(prev, timestampMs)
            prefs[Keys.LAST_READ_CHAT_BY_CREW_CSV] = formatCrewTimestampMap(current)
        }
    }

    suspend fun markCrewMapSeen(crewId: String, timestampMs: Long) {
        val cleanCrew = crewId.trim()
        if (cleanCrew.isBlank()) return
        context.crewDataStore.edit { prefs ->
            val current = parseCrewTimestampMap(prefs[Keys.LAST_SEEN_MAP_BY_CREW_CSV] ?: "").toMutableMap()
            val prev = current[cleanCrew] ?: 0L
            current[cleanCrew] = maxOf(prev, timestampMs)
            prefs[Keys.LAST_SEEN_MAP_BY_CREW_CSV] = formatCrewTimestampMap(current)
        }
    }

    suspend fun markCrewBillsSeen(crewId: String, timestampMs: Long) {
        val cleanCrew = crewId.trim()
        if (cleanCrew.isBlank()) return
        context.crewDataStore.edit { prefs ->
            val current = parseCrewTimestampMap(prefs[Keys.LAST_SEEN_BILLS_BY_CREW_CSV] ?: "").toMutableMap()
            val prev = current[cleanCrew] ?: 0L
            current[cleanCrew] = maxOf(prev, timestampMs)
            prefs[Keys.LAST_SEEN_BILLS_BY_CREW_CSV] = formatCrewTimestampMap(current)
        }
    }

    suspend fun toggleCrewMuted(crewId: String): Boolean {
        val cleanCrew = crewId.trim()
        if (cleanCrew.isBlank()) return false
        var isNowMuted = false
        context.crewDataStore.edit { prefs ->
            val current = parseMutedCrewIds(prefs[Keys.MUTED_CREW_IDS_CSV] ?: "").toMutableSet()
            if (current.contains(cleanCrew)) {
                current.remove(cleanCrew)
                isNowMuted = false
            } else {
                current.add(cleanCrew)
                isNowMuted = true
            }
            prefs[Keys.MUTED_CREW_IDS_CSV] = formatMutedCrewIds(current)
        }
        return isNowMuted
    }

    suspend fun updateAccountExtras(
        profilePhotoUri: String,
        bio: String,
        statusLine: String,
        defaultAvatarChoice: String? = null
    ) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.PROFILE_PHOTO_URI] = profilePhotoUri.trim()
            prefs[Keys.BIO] = bio.trim().take(160)
            prefs[Keys.STATUS_LINE] = statusLine.trim().ifBlank { "Down to hang!" }.take(60)
            if (defaultAvatarChoice != null) {
                prefs[Keys.DEFAULT_AVATAR_CHOICE] = defaultAvatarChoice.trim().lowercase()
            }
        }
    }

    suspend fun setDefaultAvatarChoice(choice: String) {
        context.crewDataStore.edit { it[Keys.DEFAULT_AVATAR_CHOICE] = choice.trim().lowercase() }
    }

    suspend fun syncProfileExtras(
        username: String,
        displayName: String,
        bio: String,
        gender: String?,
        showGender: Boolean,
        avatarChoice: String,
        photoUrl: String?
    ) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.MY_USERNAME] = username.trim().lowercase()
            prefs[Keys.MY_NAME] = displayName.trim().ifBlank { "You" }.take(30)
            prefs[Keys.BIO] = bio.trim().take(80)
            prefs[Keys.MY_GENDER] = gender.orEmpty()
            prefs[Keys.MY_SHOW_GENDER] = showGender
            prefs[Keys.DEFAULT_AVATAR_CHOICE] = avatarChoice.trim().lowercase()
            if (avatarChoice.equals("google", ignoreCase = true) && !photoUrl.isNullOrBlank()) {
                prefs[Keys.PROFILE_PHOTO_URI] = photoUrl
            } else if (avatarChoice.equals("blue", ignoreCase = true) || avatarChoice.equals("purple", ignoreCase = true)) {
                prefs[Keys.PROFILE_PHOTO_URI] = ""
            }
        }
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        runCatching { File(context.filesDir, "crewpin_profile_avatar.jpg").delete() }
        context.crewDataStore.edit { it.clear() }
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
                destFile.outputStream().use { output -> input.copyTo(output) }
            } != null
        }.getOrDefault(false)
        if (copied && destFile.exists() && destFile.length() > 0L) {
            "${Uri.fromFile(destFile)}?v=${System.currentTimeMillis()}"
        } else {
            trimmed
        }
    }

    suspend fun clearProfileAvatar() = withContext(Dispatchers.IO) {
        runCatching { File(context.filesDir, "crewpin_profile_avatar.jpg").delete() }
        context.crewDataStore.edit { it[Keys.PROFILE_PHOTO_URI] = "" }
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
            val pet = CrewPetKind.entries.firstOrNull { it.name == prefs[Keys.PET_KIND] } ?: CrewPetKind.CAT
            val theme = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.DARK
            val bgStyle = AppBackgroundStyle.entries.firstOrNull { it.name == prefs[Keys.BACKGROUND_STYLE] }
                ?: AppBackgroundStyle.SPOTIFY_DARK
            val presence = PresenceStatus.entries.firstOrNull { it.name == prefs[Keys.PRESENCE_STATUS] }
                ?: PresenceStatus.ONLINE
            val current = CrewSettings(
                crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
                myName = prefs[Keys.MY_NAME] ?: "You",
                myUsername = prefs[Keys.MY_USERNAME] ?: "",
                myGender = prefs[Keys.MY_GENDER] ?: "",
                myShowGender = prefs[Keys.MY_SHOW_GENDER] ?: false,
                myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
                profilePhotoUri = prefs[Keys.PROFILE_PHOTO_URI] ?: "",
                defaultAvatarChoice = prefs[Keys.DEFAULT_AVATAR_CHOICE] ?: "",
                bio = prefs[Keys.BIO] ?: "",
                statusLine = prefs[Keys.STATUS_LINE] ?: "Down to hang!",
                presenceStatus = presence,
                noteBubble = prefs[Keys.NOTE_BUBBLE] ?: "",
                currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
                inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
                petKind = pet,
                showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: false,
                themeMode = theme,
                backgroundStyle = bgStyle,
                uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.84f, 1.20f),
                fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.86f, 1.22f),
                chatBgPreset = (prefs[Keys.CHAT_BG_PRESET] ?: 0).coerceIn(0, 5),
                preferredHitsRegion = prefs[Keys.PREFERRED_HITS_REGION] ?: "us",
                compactCards = prefs[Keys.COMPACT_CARDS] ?: false,
                spotifyAccount = prefs[Keys.SPOTIFY_ACCOUNT] ?: "",
                youtubeAccount = prefs[Keys.YOUTUBE_ACCOUNT] ?: "",
                favoriteGenres = prefs[Keys.FAVORITE_GENRES] ?: "Pop, R&B, Chill",
                favoriteArtists = prefs[Keys.FAVORITE_ARTISTS] ?: "",
                signatureAnthem = prefs[Keys.SIGNATURE_ANTHEM] ?: "",
                navOrderCsv = prefs[Keys.NAV_ORDER_CSV] ?: "crew_chat,crew_map,crew_hangout,crew_vault,crew_roster",
                startRoute = prefs[Keys.START_ROUTE] ?: "crew_chat",
                showNavLabels = prefs[Keys.SHOW_NAV_LABELS] ?: true,
                hiddenNavRoutesCsv = prefs[Keys.HIDDEN_NAV_ROUTES_CSV] ?: "",
                accentColorIndex = (prefs[Keys.ACCENT_COLOR_INDEX] ?: 0).coerceIn(0, 5),
                isSunny = prefs[Keys.IS_SUNNY] ?: getIsSunnySync(),
                transitionMode = prefs[Keys.TRANSITION_MODE] ?: getTransitionModeSync(),
                welcomeBannerShown = prefs[Keys.WELCOME_BANNER_SHOWN] ?: getWelcomeBannerShownSync(),
                themePicked = prefs[Keys.THEME_PICKED] ?: getThemePickedSync(),
                streakCount = (prefs[Keys.STREAK_COUNT] ?: 0).coerceAtLeast(0),
                lastCheckInDay = prefs[Keys.LAST_CHECK_IN_DAY] ?: "",
                bingoCheckedCsv = prefs[Keys.BINGO_CHECKED_CSV] ?: "",
                lastReadChatMsByCrewCsv = prefs[Keys.LAST_READ_CHAT_BY_CREW_CSV] ?: "",
                lastSeenMapMsByCrewCsv = prefs[Keys.LAST_SEEN_MAP_BY_CREW_CSV] ?: "",
                lastSeenBillsMsByCrewCsv = prefs[Keys.LAST_SEEN_BILLS_BY_CREW_CSV] ?: "",
                mutedCrewIdsCsv = prefs[Keys.MUTED_CREW_IDS_CSV] ?: "",
                chatThemeByCrewCsv = prefs[Keys.CHAT_THEME_BY_CREW_CSV] ?: ""
            )
            val next = transform(current)
            prefs[Keys.CREW_NAME] = next.crewName
            prefs[Keys.MY_NAME] = next.myName
            prefs[Keys.MY_USERNAME] = next.myUsername
            prefs[Keys.MY_GENDER] = next.myGender
            prefs[Keys.MY_SHOW_GENDER] = next.myShowGender
            prefs[Keys.MY_EMOJI] = next.myEmoji
            prefs[Keys.PROFILE_PHOTO_URI] = next.profilePhotoUri
            prefs[Keys.DEFAULT_AVATAR_CHOICE] = next.defaultAvatarChoice
            prefs[Keys.BIO] = next.bio
            prefs[Keys.STATUS_LINE] = next.statusLine
            prefs[Keys.PRESENCE_STATUS] = next.presenceStatus.name
            prefs[Keys.NOTE_BUBBLE] = next.noteBubble
            prefs[Keys.CURRENCY] = next.currencySymbol
            prefs[Keys.INVITE_CODE] = next.inviteCode
            prefs[Keys.PET_KIND] = next.petKind.name
            prefs[Keys.SHOW_BEGINNER_GUIDE] = next.showBeginnerGuide
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.BACKGROUND_STYLE] = next.backgroundStyle.name
            prefs[Keys.UI_SCALE] = next.uiScale.coerceIn(0.84f, 1.20f)
            prefs[Keys.FONT_SCALE] = next.fontScale.coerceIn(0.86f, 1.22f)
            prefs[Keys.CHAT_BG_PRESET] = next.chatBgPreset.coerceIn(0, 5)
            prefs[Keys.PREFERRED_HITS_REGION] = next.preferredHitsRegion
            prefs[Keys.COMPACT_CARDS] = next.compactCards
            prefs[Keys.SPOTIFY_ACCOUNT] = next.spotifyAccount
            prefs[Keys.YOUTUBE_ACCOUNT] = next.youtubeAccount
            prefs[Keys.FAVORITE_GENRES] = next.favoriteGenres
            prefs[Keys.FAVORITE_ARTISTS] = next.favoriteArtists
            prefs[Keys.SIGNATURE_ANTHEM] = next.signatureAnthem
            prefs[Keys.NAV_ORDER_CSV] = next.navOrderCsv
            prefs[Keys.START_ROUTE] = next.startRoute
            prefs[Keys.SHOW_NAV_LABELS] = next.showNavLabels
            prefs[Keys.HIDDEN_NAV_ROUTES_CSV] = next.hiddenNavRoutesCsv
            prefs[Keys.ACCENT_COLOR_INDEX] = next.accentColorIndex.coerceIn(0, 5)
            prefs[Keys.IS_SUNNY] = next.isSunny
            prefs[Keys.TRANSITION_MODE] = next.transitionMode
            prefs[Keys.WELCOME_BANNER_SHOWN] = next.welcomeBannerShown
            prefs[Keys.THEME_PICKED] = next.themePicked
            prefs[Keys.STREAK_COUNT] = next.streakCount.coerceAtLeast(0)
            prefs[Keys.LAST_CHECK_IN_DAY] = next.lastCheckInDay
            prefs[Keys.BINGO_CHECKED_CSV] = next.bingoCheckedCsv
            prefs[Keys.LAST_READ_CHAT_BY_CREW_CSV] = next.lastReadChatMsByCrewCsv
            prefs[Keys.LAST_SEEN_MAP_BY_CREW_CSV] = next.lastSeenMapMsByCrewCsv
            prefs[Keys.LAST_SEEN_BILLS_BY_CREW_CSV] = next.lastSeenBillsMsByCrewCsv
            prefs[Keys.MUTED_CREW_IDS_CSV] = next.mutedCrewIdsCsv
            prefs[Keys.CHAT_THEME_BY_CREW_CSV] = next.chatThemeByCrewCsv
            syncPrefs.edit()
                .putBoolean("is_sunny", next.isSunny)
                .putString("transition_mode", next.transitionMode)
                .putBoolean("welcome_banner_shown", next.welcomeBannerShown)
                .putBoolean("theme_picked", next.themePicked)
                .apply()
        }
    }

    suspend fun setChatThemeByCrewCsv(csv: String) {
        context.crewDataStore.edit { prefs ->
            prefs[Keys.CHAT_THEME_BY_CREW_CSV] = csv
        }
    }

    val spotifyAuthFlow: Flow<com.example.data.music.SpotifyTokenSession> = context.crewDataStore.data.map { prefs ->
        com.example.data.music.SpotifyTokenSession(
            accessToken = "",
            refreshToken = "",
            expiresAtMs = 0L,
            userId = prefs[Keys.SPOTIFY_USER_ID] ?: "",
            displayName = prefs[Keys.SPOTIFY_DISPLAY_NAME] ?: "",
            profileUrl = prefs[Keys.SPOTIFY_PROFILE_URL] ?: ""
        )
    }

    val spotifyAutoStreamSyncFlow: Flow<Boolean> = context.crewDataStore.data.map { prefs ->
        prefs[Keys.SPOTIFY_AUTO_STREAM_SYNC] ?: true
    }

    suspend fun saveSpotifyProfileMeta(userId: String, displayName: String, profileUrl: String) {
        context.crewDataStore.edit { prefs ->
            prefs.remove(Keys.SPOTIFY_ACCESS_TOKEN)
            prefs.remove(Keys.SPOTIFY_REFRESH_TOKEN)
            prefs.remove(Keys.SPOTIFY_EXPIRES_AT_MS)
            prefs.remove(Keys.SPOTIFY_PKCE_VERIFIER)
            prefs.remove(Keys.SPOTIFY_PKCE_STATE)
            if (userId.isNotBlank()) prefs[Keys.SPOTIFY_USER_ID] = userId
            if (displayName.isNotBlank()) prefs[Keys.SPOTIFY_DISPLAY_NAME] = displayName
            if (profileUrl.isNotBlank()) {
                prefs[Keys.SPOTIFY_PROFILE_URL] = profileUrl
                prefs[Keys.SPOTIFY_ACCOUNT] = profileUrl
            }
        }
    }

    suspend fun clearSpotifySession() {
        context.crewDataStore.edit { prefs ->
            prefs.remove(Keys.SPOTIFY_ACCESS_TOKEN)
            prefs.remove(Keys.SPOTIFY_REFRESH_TOKEN)
            prefs.remove(Keys.SPOTIFY_EXPIRES_AT_MS)
            prefs.remove(Keys.SPOTIFY_USER_ID)
            prefs.remove(Keys.SPOTIFY_DISPLAY_NAME)
            prefs.remove(Keys.SPOTIFY_PROFILE_URL)
            prefs.remove(Keys.SPOTIFY_PKCE_VERIFIER)
            prefs.remove(Keys.SPOTIFY_PKCE_STATE)
        }
    }

    suspend fun setSpotifyAutoStreamSync(enabled: Boolean) {
        context.crewDataStore.edit { it[Keys.SPOTIFY_AUTO_STREAM_SYNC] = enabled }
    }
}
