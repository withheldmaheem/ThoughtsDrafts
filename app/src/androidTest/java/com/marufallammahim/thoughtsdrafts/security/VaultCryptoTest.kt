package com.marufallammahim.thoughtsdrafts.security

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VaultCryptoTest {
    private val crypto = VaultCrypto()

    @Test
    fun encryptDecryptRoundTrip() {
        val original = "private journal entry".toByteArray()
        val encrypted = crypto.encrypt(original)
        assertNotEquals(String(original), encrypted)
        assertArrayEquals(original, crypto.decrypt(encrypted))
    }

    @Test(expected = Exception::class)
    fun modifiedCiphertextIsRejected() {
        val encrypted = crypto.encrypt("vault text".toByteArray())
        val bytes = android.util.Base64.decode(encrypted, android.util.Base64.NO_WRAP)
        bytes[bytes.lastIndex] = (bytes.last().toInt() xor 0x01).toByte()
        crypto.decrypt(android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP))
    }
}
