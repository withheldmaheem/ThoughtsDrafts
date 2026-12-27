package com.marufallammahim.thoughtsdrafts.security
import com.marufallammahim.thoughtsdrafts.data.VaultDao
import com.marufallammahim.thoughtsdrafts.data.VaultNoteEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.Base64

class VaultRepositoryTest {
    @Test
    fun vaultRejectsAccessWhileLocked() {
        runBlocking {
            val session = VaultSession()
            val repo = VaultRepository(FakeDao(), TestCipher, session)
            assertThrows(IllegalStateException::class.java) {
                runBlocking { repo.save("secret") }
            }
        }
    }

    @Test
    fun onlyCiphertextIsPersistedAndUnlockedReadRestoresPlaintext() {
        runBlocking {
            val dao = FakeDao()
            val session = VaultSession()
            session.unlock()
            val repo = VaultRepository(dao, TestCipher, session)

            repo.save("private thought", "v1")
            assertFalse(dao.records.getValue("v1").ciphertext.contains("private thought"))
            assertEquals("private thought", repo.read("v1"))

            session.lock()
            assertThrows(IllegalStateException::class.java) {
                runBlocking { repo.read("v1") }
            }
        }
    }

    @Test
    fun decryptedVaultListIsAvailableOnlyDuringUnlockedSession() {
        runBlocking {
            val dao = FakeDao()
            val session = VaultSession()
            val repo = VaultRepository(dao, TestCipher, session)
            session.unlock()
            repo.save("visible only while unlocked", "v2")

            val unlockedNotes = repo.observeDecryptedNotes().first()
            assertEquals(1, unlockedNotes.size)
            assertEquals("visible only while unlocked", unlockedNotes.single().content)

            session.lock()
            assertEquals(emptyList<VaultNoteContent>(), repo.observeDecryptedNotes().first())
        }
    }

    @Test
    fun vaultNoteCanBeDeletedAfterUnlock() {
        runBlocking {
            val dao = FakeDao()
            val session = VaultSession()
            session.unlock()
            val repo = VaultRepository(dao, TestCipher, session)
            repo.save("remove me", "v3")
            repo.delete("v3")
            assertFalse(dao.records.containsKey("v3"))
        }
    }

    @Test
    fun invalidatedVaultKeyIsPresentedAsRecoverableError() {
        runBlocking {
            val dao = FakeDao()
            dao.records["invalidated"] = VaultNoteEntity("invalidated", "unreadable")
            val session = VaultSession().apply { unlock() }
            val invalidatedCipher = object : VaultCipher {
                override fun encrypt(plainText: ByteArray): String = error("not used")
                override fun decrypt(ciphertext: String): ByteArray =
                    throw VaultKeyInvalidatedException(IllegalStateException("test invalidation"))
            }
            val repo = VaultRepository(dao, invalidatedCipher, session)
            val note = repo.observeDecryptedNotes().first().single()
            assertEquals("Vault key is no longer available. Reset Vault security before creating new private notes.", note.error)
            assertEquals(null, note.content)
        }
    }

    private object TestCipher : VaultCipher {
        override fun encrypt(plainText: ByteArray) =
            Base64.getEncoder().encodeToString(plainText)
        override fun decrypt(ciphertext: String) =
            Base64.getDecoder().decode(ciphertext)
    }

    private class FakeDao : VaultDao {
        val records = mutableMapOf<String, VaultNoteEntity>()
        override fun observeVaultNotes(): Flow<List<VaultNoteEntity>> =
            flowOf(records.values.toList())
        override suspend fun getVaultNote(id: String) = records[id]
        override suspend fun upsertVaultNote(note: VaultNoteEntity) {
            records[note.id] = note
        }
        override suspend fun deleteVaultNote(id: String) {
            records.remove(id)
        }
    }
}
