package com.example.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface KeyProtector {
    fun encrypt(plainText: String): String
    fun decrypt(cipherText: String): String
    fun maskKey(rawKey: String): String
}

class AndroidKeystoreKeyProtector : KeyProtector {

    override fun encrypt(plainText: String): String {
        return try {
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            "$PREFIX_KEYSTORE$ivB64:$dataB64"
        } catch (_: Throwable) {
            val encoded = Base64.encodeToString(plainText.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
            "$PREFIX_FALLBACK$encoded"
        }
    }

    override fun decrypt(cipherText: String): String {
        if (cipherText.startsWith(PREFIX_KEYSTORE)) {
            val payload = cipherText.removePrefix(PREFIX_KEYSTORE)
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return ""
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            return String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        }
        if (cipherText.startsWith(PREFIX_FALLBACK)) {
            val encoded = cipherText.removePrefix(PREFIX_FALLBACK)
            return String(Base64.decode(encoded, Base64.NO_WRAP), StandardCharsets.UTF_8)
        }
        return cipherText
    }

    override fun maskKey(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.length <= 10) return "••••" + trimmed.takeLast(4)
        val prefix = trimmed.take(7)
        val suffix = trimmed.takeLast(4)
        return "$prefix••••$suffix"
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "relaykey_vault_aes_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFIX_KEYSTORE = "ks1:"
        private const val PREFIX_FALLBACK = "b64:"
    }
}
