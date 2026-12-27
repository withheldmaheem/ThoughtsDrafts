package com.marufallammahim.thoughtsdrafts.security

import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.SecretKey

class VaultCryptoKeyManagerTest {
    @Test fun injectedKeyManagerInvalidationUsesRecoverableVaultError() {
        val manager = object : VaultKeyManager {
            override fun getOrCreateKey(): SecretKey {
                throw VaultKeyInvalidatedException(IllegalStateException("simulated Android Keystore invalidation"))
            }
        }
        val error = runCatching { VaultCrypto(manager).encrypt("private".toByteArray()) }.exceptionOrNull()
        assertTrue(error is VaultKeyInvalidatedException)
        assertTrue(error?.message?.contains("Reset Vault security") == true)
    }

    @Test fun keyManagerInterfaceCanBeInjectedWithoutCreatingPlatformKeystore() {
        var requested = false
        val manager = object : VaultKeyManager {
            override fun getOrCreateKey(): SecretKey {
                requested = true
                throw VaultKeyInvalidatedException(IllegalStateException("key unavailable"))
            }
        }
        val error = runCatching { VaultCrypto(manager).encrypt("private".toByteArray()) }.exceptionOrNull()
        assertTrue(error is VaultKeyInvalidatedException)
        assertTrue(requested)
    }
}
