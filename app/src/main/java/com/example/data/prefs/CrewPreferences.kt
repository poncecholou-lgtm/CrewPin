package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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

data class CrewSettings(
    val crewName: String = "My Crew",
    val myName: String = "You",
    val myEmoji: String = "😎",
    val currencySymbol: String = defaultCurrencySymbol(),
    val inviteCode: String = "CREW-101",
    val petKind: CrewPetKind = CrewPetKind.CAT,
    val showBeginnerGuide: Boolean = true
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
        val CURRENCY = stringPreferencesKey("currency_symbol")
        val INVITE_CODE = stringPreferencesKey("invite_code")
        val PET_KIND = stringPreferencesKey("pet_kind")
        val SHOW_BEGINNER_GUIDE = booleanPreferencesKey("show_beginner_guide")
    }

    val settings: Flow<CrewSettings> = context.crewDataStore.data.map { prefs ->
        val petName = prefs[Keys.PET_KIND]
        val pet = CrewPetKind.entries.firstOrNull { it.name == petName } ?: CrewPetKind.CAT
        CrewSettings(
            crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
            myName = prefs[Keys.MY_NAME] ?: "You",
            myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
            currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
            inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
            petKind = pet,
            showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: true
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

    suspend fun update(transform: (CrewSettings) -> CrewSettings) {
        context.crewDataStore.edit { prefs ->
            val petName = prefs[Keys.PET_KIND]
            val pet = CrewPetKind.entries.firstOrNull { it.name == petName } ?: CrewPetKind.CAT
            val current = CrewSettings(
                crewName = prefs[Keys.CREW_NAME] ?: "My Crew",
                myName = prefs[Keys.MY_NAME] ?: "You",
                myEmoji = prefs[Keys.MY_EMOJI] ?: "😎",
                currencySymbol = prefs[Keys.CURRENCY] ?: defaultCurrencySymbol(),
                inviteCode = prefs[Keys.INVITE_CODE] ?: "CREW-101",
                petKind = pet,
                showBeginnerGuide = prefs[Keys.SHOW_BEGINNER_GUIDE] ?: true
            )
            val next = transform(current)
            prefs[Keys.CREW_NAME] = next.crewName
            prefs[Keys.MY_NAME] = next.myName
            prefs[Keys.MY_EMOJI] = next.myEmoji
            prefs[Keys.CURRENCY] = next.currencySymbol
            prefs[Keys.INVITE_CODE] = next.inviteCode
            prefs[Keys.PET_KIND] = next.petKind.name
            prefs[Keys.SHOW_BEGINNER_GUIDE] = next.showBeginnerGuide
        }
    }
}
