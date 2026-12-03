package com.secretai.keyboard.security

import android.content.Context
import android.util.Base64
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores small secrets encrypted with an Android Keystore-backed AES-GCM key.
 *
 * The plaintext never touches disk. Only the Base64-encoded IV + ciphertext is
 * persisted in a private SharedPreferences file.
 *
 * IMPORTANT LIMITATION (documented in README/PRIVACY):
 * An API key stored on a client device is never cryptographically impossible
 * to extract on a rooted device. This storage raises the bar significantly,
 * but it is not a substitute for a server-side proxy. The key is used directly
 * by the app, so a determined attacker on a rooted device can still read it.
 */
class SecureStorage(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val keyManager = KeyManager()

    fun saveApiKey(apiKey: String) {
        if (apiKey.isBlank()) {
            deleteApiKey()
            return
        }
        val encrypted = encrypt(apiKey.trim())
        prefs.edit().putString(KEY_API, encrypted).apply()
    }

    fun getApiKey(): String? {
        val encoded = prefs.getString(KEY_API, null) ?: return null
        return runCatching { decrypt(encoded) }
            .onFailure {
                // Key may have been invalidated (e.g. after a device restore
                // or keystore reset). Treat as absent and clean up.
                prefs.edit().remove(KEY_API).apply()
            }
            .getOrNull()
    }

    fun hasApiKey(): Boolean = getApiKey()?.isNotBlank() == true

    fun deleteApiKey() {
        prefs.edit().remove(KEY_API).apply()
    }

    private fun encrypt(plain: String): String {
        val key = keyManager.getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + cipherText.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(cipherText, 0, combined, iv.size, cipherText.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val key = keyManager.getOrCreateKey()
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = GCM_IV_LENGTH
        require(combined.size > ivLen) { "Ciphertext too short" }
        val iv = combined.copyOfRange(0, ivLen)
        val cipherText = combined.copyOfRange(ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(cipherText), StandardCharsets.UTF_8)
    }

    companion object {
        private const val PREFS_NAME = "secret_ai_secure"
        private const val KEY_API = "enrai_api_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
    }
}
