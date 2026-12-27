package com.marufallammahim.thoughtsdrafts.security

import com.marufallammahim.thoughtsdrafts.data.VaultDao
import com.marufallammahim.thoughtsdrafts.data.VaultNoteEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

interface VaultCipher { fun encrypt(plainText: ByteArray): String; fun decrypt(ciphertext: String): ByteArray }

data class VaultNoteContent(val id: String, val content: String?, val updatedAt: Long, val error: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class VaultRepository(
    private val dao: VaultDao,
    private val cipher: VaultCipher,
    private val session: VaultSession,
    private val ioDispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.IO
) {
    fun observeDecryptedNotes(): Flow<List<VaultNoteContent>> =
        session.unlocked.flatMapLatest { unlocked ->
            if (!unlocked) {
                flowOf(emptyList())
            } else {
                dao.observeVaultNotes().mapLatest { records ->
                    val decrypted = records.map { record ->
                        try {
                            VaultNoteContent(record.id, decrypt(record.ciphertext), record.updatedAt)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (invalidated: VaultKeyInvalidatedException) {
                            VaultNoteContent(record.id, null, record.updatedAt, invalidated.message)
                        } catch (_: Exception) {
                            VaultNoteContent(record.id, null, record.updatedAt, "Unable to decrypt this Vault note.")
                        }
                    }
                    if (session.unlocked.value) decrypted else emptyList()
                }.flowOn(ioDispatcher)
            }
        }

    suspend fun save(plainText: String, id: String = UUID.randomUUID().toString()) = withContext(ioDispatcher) {
        check(session.unlocked.value) { "Vault is locked" }
        require(plainText.isNotBlank()) { "Vault note cannot be empty" }
        val bytes = plainText.toByteArray(Charsets.UTF_8)
        try {
            val encrypted = cipher.encrypt(bytes)
            check(session.unlocked.value) { "Vault was locked before the note could be saved" }
            dao.upsertVaultNote(VaultNoteEntity(id, encrypted))
        } finally {
            bytes.fill(0)
        }
    }

    suspend fun read(id: String): String = withContext(ioDispatcher) {
        check(session.unlocked.value) { "Vault is locked" }
        val record = dao.getVaultNote(id) ?: throw NoSuchElementException("Vault note not found")
        decrypt(record.ciphertext)
    }

    private fun decrypt(ciphertext: String): String {
        check(session.unlocked.value) { "Vault is locked" }
        val bytes = cipher.decrypt(ciphertext)
        try {
            check(session.unlocked.value) { "Vault was locked while reading the note" }
            return String(bytes, Charsets.UTF_8)
        } finally { bytes.fill(0) }
    }

    suspend fun delete(id: String) = withContext(ioDispatcher) {
        check(session.unlocked.value) { "Vault is locked" }
        dao.deleteVaultNote(id)
    }
}
