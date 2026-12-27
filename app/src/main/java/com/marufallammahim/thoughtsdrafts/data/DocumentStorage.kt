package com.marufallammahim.thoughtsdrafts.data

import android.content.ContentResolver
import android.net.Uri
import java.io.InputStream
import java.io.OutputStream

interface DocumentStorage {
    fun openRead(uri: String): InputStream
    fun openWrite(uri: String): OutputStream
}

class SafDocumentStorage(private val resolver: ContentResolver) : DocumentStorage {
    override fun openRead(uri: String) = resolver.openInputStream(Uri.parse(uri))
        ?: throw IllegalStateException("The selected document cannot be opened")
    override fun openWrite(uri: String) = resolver.openOutputStream(Uri.parse(uri), "wt")
        ?: throw IllegalStateException("The selected document cannot be written")
}

class BackupService(private val storage: DocumentStorage) {
    fun export(uri: String, snapshot: BackupSnapshot, format: BackupFormat) {
        val bytes = BackupCodec.encode(snapshot, format)
        storage.openWrite(uri).use { it.write(bytes) }
    }
    fun import(uri: String, format: BackupFormat): BackupSnapshot =
        storage.openRead(uri).use { BackupCodec.decode(it.readBytes(), format) }
}
