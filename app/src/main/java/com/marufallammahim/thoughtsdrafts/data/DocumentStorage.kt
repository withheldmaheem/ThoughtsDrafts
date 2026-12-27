package com.marufallammahim.thoughtsdrafts.data

import android.content.ContentResolver
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

interface DocumentStorage {
    fun openRead(uri: String): InputStream
    fun openWrite(uri: String): OutputStream
}

class SafDocumentStorage(private val resolver: ContentResolver) : DocumentStorage {
    override fun openRead(uri: String) = resolver.openInputStream(Uri.parse(uri))
        ?: throw IllegalStateException("The selected document cannot be opened")
    override fun openWrite(uri: String): OutputStream {
        val document = Uri.parse(uri)
        val firstAttempt = runCatching { resolver.openOutputStream(document, "wt") }.getOrNull()
        return firstAttempt ?: resolver.openOutputStream(document, "w")
            ?: throw IllegalStateException("The selected document cannot be written")
    }
}

class BackupService(private val storage: DocumentStorage) {
    fun export(uri: String, snapshot: BackupSnapshot, format: BackupFormat) {
        val bytes = BackupCodec.encode(snapshot, format)
        storage.openWrite(uri).use { it.write(bytes) }
    }

    fun import(uri: String, format: BackupFormat): BackupSnapshot =
        storage.openRead(uri).use { input ->
            BackupCodec.decode(input.readBounded(MAX_BACKUP_INPUT_BYTES), format)
        }

    fun exportEncrypted(uri: String, snapshot: BackupSnapshot, format: BackupFormat, passphrase: CharArray) {
        val plain = BackupCodec.encode(snapshot, format)
        try {
            val encrypted = EncryptedBackupCodec.encrypt(plain, passphrase)
            storage.openWrite(uri).use { it.write(encrypted) }
        } finally {
            plain.fill(0)
        }
    }

    fun importEncrypted(uri: String, format: BackupFormat, passphrase: CharArray): BackupSnapshot =
        storage.openRead(uri).use { input ->
            val plain = EncryptedBackupCodec.decrypt(input.readBounded(MAX_BACKUP_INPUT_BYTES), passphrase)
            try { BackupCodec.decode(plain, format) } finally { plain.fill(0) }
        }

    private companion object {
        const val MAX_BACKUP_INPUT_BYTES = 24 * 1024 * 1024
    }
}

private fun InputStream.readBounded(maxBytes: Int): ByteArray {
    val output = ByteArrayOutputStream(minOf(maxBytes, 8 * 1024))
    val buffer = ByteArray(8 * 1024)
    var totalBytes = 0

    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count == 0) {
            val singleByte = read()
            if (singleByte < 0) break
            if (totalBytes == maxBytes) {
                throw BackupValidationException("Backup input exceeds the 24 MiB limit")
            }
            output.write(singleByte)
            totalBytes++
            continue
        }

        if (count > maxBytes - totalBytes) {
            throw BackupValidationException("Backup input exceeds the 24 MiB limit")
        }
        output.write(buffer, 0, count)
        totalBytes += count
    }

    return output.toByteArray()
}
