package com.example.data.music

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "crewpin_spotify_oauth_vault_key_v1"
private const val CIPHER_TRANSFORM = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128
private const val VAULT_FILE = "spotify_oauth_vault.enc"
private const val PKCE_FILE = "spotify_pkce_vault.enc"

/**
 * Encrypts Spotify OAuth tokens and pending PKCE state at rest on-device using
 * an Android Keystore AES-256-GCM key. Tokens are never written to Firestore or
 * plaintext DataStore preferences.
 */
class SpotifyTokenVault(private val context: Context) {

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    private fun encryptToFile(fileName: String, plainJson: String) {
        val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        val envelope = JSONObject()
            .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
            .put("ct", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
            .toString()
        File(context.noBackupFilesDir, fileName).writeText(envelope, Charsets.UTF_8)
    }

    private fun decryptFromFile(fileName: String): String? {
        val file = File(context.noBackupFilesDir, fileName)
        if (!file.exists()) return null
        return runCatching {
            val envelope = JSONObject(file.readText(Charsets.UTF_8))
            val iv = Base64.decode(envelope.getString("iv"), Base64.NO_WRAP)
            val ciphertext = Base64.decode(envelope.getString("ct"), Base64.NO_WRAP)
            val cipher = Cipher.getInstance(CIPHER_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    suspend fun saveSession(session: SpotifyTokenSession) = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("access_token", session.accessToken)
                .put("refresh_token", session.refreshToken)
                .put("expires_at_ms", session.expiresAtMs)
                .put("user_id", session.userId)
                .put("display_name", session.displayName)
                .put("profile_url", session.profileUrl)
                .toString()
            encryptToFile(VAULT_FILE, payload)
        }
    }

    suspend fun loadSession(): SpotifyTokenSession? = withContext(Dispatchers.IO) {
        val raw = decryptFromFile(VAULT_FILE) ?: return@withContext null
        runCatching {
            val json = JSONObject(raw)
            val session = SpotifyTokenSession(
                accessToken = json.optString("access_token"),
                refreshToken = json.optString("refresh_token"),
                expiresAtMs = json.optLong("expires_at_ms", 0L),
                userId = json.optString("user_id"),
                displayName = json.optString("display_name"),
                profileUrl = json.optString("profile_url")
            )
            if (session.isConnected) session else null
        }.getOrNull()
    }

    suspend fun clearSession() = withContext(Dispatchers.IO) {
        runCatching { File(context.noBackupFilesDir, VAULT_FILE).delete() }
        runCatching { File(context.noBackupFilesDir, PKCE_FILE).delete() }
    }

    suspend fun savePkcePending(verifier: String, state: String) = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("verifier", verifier)
                .put("state", state)
                .toString()
            encryptToFile(PKCE_FILE, payload)
        }
    }

    suspend fun consumePkcePending(): Pair<String, String> = withContext(Dispatchers.IO) {
        val raw = decryptFromFile(PKCE_FILE)
        runCatching { File(context.noBackupFilesDir, PKCE_FILE).delete() }
        if (raw.isNullOrBlank()) return@withContext "" to ""
        runCatching {
            val json = JSONObject(raw)
            json.optString("verifier") to json.optString("state")
        }.getOrDefault("" to "")
    }
}
