package com.secretai.keyboard.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Manages the AES key stored in the Android Keystore.
 *
 * The key never leaves the hardware-backed keystore (or the Keystore-backed
 * software implementation on older devices). We only use it to encrypt the
 * API key before writing it to disk.
 */
class KeyManager {

    private val keyAlias = "secret_ai_master_key"

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    }

    @Synchronized
    fun getOrCreateKey(): SecretKey {
        val existing = runCatching { keyStore.getKey(keyAlias, null) as? SecretKey }.getOrNull()
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    @Synchronized
    fun deleteKey() {
        runCatching {
            if (keyStore.containsAlias(keyAlias)) {
                keyStore.deleteEntry(keyAlias)
            }
        }
    }
}
