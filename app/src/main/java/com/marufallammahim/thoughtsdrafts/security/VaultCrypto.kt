package com.marufallammahim.thoughtsdrafts.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Authenticated encryption primitive for vault payloads.
 *
 * Call only after the app's Vault access gate has succeeded. The gate may require
 * biometrics/device credentials according to the user's privacy preference; the
 * AES-GCM key configuration is deliberately stable for existing ciphertext.
 * The IV is stored with the ciphertext; AES-GCM authenticates both integrity
 * and confidentiality. Never log plaintext, IVs, or ciphertext.
 */
interface VaultKeyManager {
    fun getOrCreateKey(): SecretKey
}

class VaultKeyInvalidatedException(cause: Throwable) :
    IllegalStateException("Vault key is no longer available. Reset Vault security before creating new private notes.", cause)

class AndroidKeystoreVaultKeyManager(
    private val alias: String = "thoughtsdrafts.vault.aes256gcm"
) : VaultKeyManager {
    override fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

class VaultCrypto(
    private val keyManager: VaultKeyManager = AndroidKeystoreVaultKeyManager()
) : VaultCipher {
    private val transformation = "AES/GCM/NoPadding"
    private val tagLengthBits = 128

    override fun encrypt(plainText: ByteArray): String = try {
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.ENCRYPT_MODE, keyManager.getOrCreateKey())
        Base64.encodeToString(cipher.iv + cipher.doFinal(plainText), Base64.NO_WRAP)
    } catch (error: KeyPermanentlyInvalidatedException) {
        throw VaultKeyInvalidatedException(error)
    }

    override fun decrypt(ciphertext: String): ByteArray = try {
        val payload = Base64.decode(ciphertext, Base64.NO_WRAP)
        require(payload.size > 12 + 16) { "Invalid encrypted vault payload" }
        val iv = payload.copyOfRange(0, 12)
        val encryptedBytes = payload.copyOfRange(12, payload.size)
        val cipher = Cipher.getInstance(transformation)
        cipher.init(Cipher.DECRYPT_MODE, keyManager.getOrCreateKey(), GCMParameterSpec(tagLengthBits, iv))
        cipher.doFinal(encryptedBytes)
    } catch (error: KeyPermanentlyInvalidatedException) {
        throw VaultKeyInvalidatedException(error)
    }
}
