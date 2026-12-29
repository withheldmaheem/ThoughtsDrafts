package com.marufallammahim.thoughtsdrafts.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSnapshot(
    val notes: List<NoteEntity>,
    val tasks: List<TaskEntity>,
    val projects: List<ProjectEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList()
)

enum class BackupFormat { MARKDOWN, JSON, ZIP }
class BackupValidationException(message: String) : IllegalArgumentException(message)

object BackupCodec {
    private const val VERSION = 1
    private const val JSON_ENTRY = "thoughtsdrafts.json"
    private const val MARKDOWN_ENTRY = "thoughtsdrafts.md"
    private const val MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES = 16L * 1024 * 1024
    private const val MAX_ZIP_TOTAL_UNCOMPRESSED_BYTES = 24L * 1024 * 1024

    fun encode(snapshot: BackupSnapshot, format: BackupFormat): ByteArray {
        validate(snapshot)
        return when (format) {
            BackupFormat.JSON -> toJson(snapshot).toByteArray(Charsets.UTF_8)
            BackupFormat.MARKDOWN -> toMarkdown(snapshot).toByteArray(Charsets.UTF_8)
            BackupFormat.ZIP -> ByteArrayOutputStream().use { bytes ->
                ZipOutputStream(bytes).use { zip ->
                    zip.putNextEntry(ZipEntry(JSON_ENTRY))
                    zip.write(toJson(snapshot).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                    zip.putNextEntry(ZipEntry(MARKDOWN_ENTRY))
                    zip.write(toMarkdown(snapshot).toByteArray(Charsets.UTF_8))
                    zip.closeEntry()
                }
                bytes.toByteArray()
            }
        }
    }

    fun decode(bytes: ByteArray, format: BackupFormat): BackupSnapshot {
        val snapshot = when (format) {
            BackupFormat.JSON -> parseJson(bytes.toString(Charsets.UTF_8))
            BackupFormat.MARKDOWN -> parseMarkdown(bytes.toString(Charsets.UTF_8))
            BackupFormat.ZIP -> decodeZip(bytes)
        }
        validate(snapshot)
        return snapshot
    }

    private fun decodeZip(bytes: ByteArray): BackupSnapshot {
        var json: ByteArray? = null
        var totalUncompressedBytes = 0L
        val seenEntries = mutableSetOf<String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.isDirectory || entry.name !in setOf(JSON_ENTRY, MARKDOWN_ENTRY)) {
                    throw BackupValidationException("ZIP backup contains an unsupported entry")
                }
                if (!seenEntries.add(entry.name)) {
                    throw BackupValidationException("ZIP backup contains a duplicate entry")
                }
                if (entry.size > MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES) {
                    throw BackupValidationException("ZIP backup entry exceeds the 16 MiB uncompressed limit")
                }
                val captureJson = entry.name == JSON_ENTRY
                val output = if (captureJson) ByteArrayOutputStream() else null
                val buffer = ByteArray(8192)
                var entryUncompressedBytes = 0L
                while (true) {
                    val count = zip.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    entryUncompressedBytes += count.toLong()
                    totalUncompressedBytes += count.toLong()
                    if (entryUncompressedBytes > MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES ||
                        totalUncompressedBytes > MAX_ZIP_TOTAL_UNCOMPRESSED_BYTES
                    ) {
                        throw BackupValidationException("ZIP backup exceeds the uncompressed size limit")
                    }
                    output?.write(buffer, 0, count)
                }
                if (entry.size >= 0 && entry.size != entryUncompressedBytes) {
                    throw BackupValidationException("ZIP backup entry size does not match its contents")
                }
                if (captureJson) json = output?.toByteArray()
                zip.closeEntry()
            }
        }
        return parseJson(
            json?.toString(Charsets.UTF_8)
                ?: throw BackupValidationException("ZIP backup is missing $JSON_ENTRY")
        )
    }

    private fun toJson(snapshot: BackupSnapshot): String {
        val root = JSONObject().put("format", "thoughtsdrafts").put("version", VERSION)
        val notes = JSONArray()
        snapshot.notes.forEach { note ->
            notes.put(
                JSONObject()
                    .put("id", note.id)
                    .put("title", note.title)
                    .put("body", note.body)
                    .put("category", note.category)
                    .put("projectId", note.projectId ?: JSONObject.NULL)
                    .put("pinned", note.pinned)
                    .put("archived", note.archived)
                    .put("createdAt", note.createdAt)
                    .put("updatedAt", note.updatedAt)
                    .put("tags", note.tags)
                    .put("reminderAt", note.reminderAt ?: JSONObject.NULL)
                    .put("paperColorKey", note.paperColorKey)
            )
        }
        val tasks = JSONArray()
        snapshot.tasks.forEach { task ->
            tasks.put(
                JSONObject()
                    .put("id", task.id)
                    .put("title", task.title)
                    .put("completed", task.completed)
                    .put("priority", task.priority)
                    .put("dueAt", task.dueAt ?: JSONObject.NULL)
                    .put("category", task.category)
                    .put("updatedAt", task.updatedAt)
            )
        }
        val projects = JSONArray()
        snapshot.projects.forEach { project ->
            projects.put(
                JSONObject()
                    .put("id", project.id)
                    .put("name", project.name)
                    .put("archived", project.archived)
                    .put("createdAt", project.createdAt)
                    .put("updatedAt", project.updatedAt)
            )
        }
        val transactions = JSONArray()
        snapshot.transactions.forEach { transaction ->
            transactions.put(
                JSONObject()
                    .put("id", transaction.id)
                    .put("title", transaction.title)
                    .put("amountMinor", transaction.amountMinor)
                    .put("type", transaction.type)
                    .put("category", transaction.category)
                    .put("noteText", transaction.noteText)
                    .put("occurredAt", transaction.occurredAt)
                    .put("createdAt", transaction.createdAt)
                    .put("updatedAt", transaction.updatedAt)
            )
        }
        return root.put("notes", notes)
            .put("tasks", tasks)
            .put("projects", projects)
            .put("transactions", transactions)
            .toString()
    }

    private fun parseJson(raw: String): BackupSnapshot = try {
        val root = JSONObject(raw)
        if (root.getString("format") != "thoughtsdrafts" || root.getInt("version") != VERSION) {
            throw BackupValidationException("Unsupported backup format or version")
        }
        val noteArray = root.getJSONArray("notes")
        val taskArray = root.getJSONArray("tasks")
        val projectArray = root.optJSONArray("projects") ?: JSONArray()
        val transactionArray = root.optJSONArray("transactions") ?: JSONArray()

        val notes = (0 until noteArray.length()).map { index ->
            val note = noteArray.getJSONObject(index)
            NoteEntity(
                id = note.getString("id"),
                title = note.getString("title"),
                body = note.getString("body"),
                category = note.getString("category"),
                projectId = if (note.isNull("projectId")) null else note.getString("projectId"),
                pinned = note.getBoolean("pinned"),
                archived = note.getBoolean("archived"),
                createdAt = note.getLong("createdAt"),
                updatedAt = note.getLong("updatedAt"),
                tags = note.optString("tags", ""),
                reminderAt = if (!note.has("reminderAt") || note.isNull("reminderAt")) null else note.getLong("reminderAt"),
                paperColorKey = note.optString("paperColorKey", "DEFAULT")
            )
        }
        val tasks = (0 until taskArray.length()).map { index ->
            val task = taskArray.getJSONObject(index)
            TaskEntity(
                task.getString("id"),
                task.getString("title"),
                task.getBoolean("completed"),
                task.getInt("priority"),
                if (task.isNull("dueAt")) null else task.getLong("dueAt"),
                task.getString("category"),
                task.getLong("updatedAt")
            )
        }
        val projects = (0 until projectArray.length()).map { index ->
            val project = projectArray.getJSONObject(index)
            ProjectEntity(
                project.getString("id"),
                project.getString("name"),
                project.optBoolean("archived", false),
                project.optLong("createdAt", 0L),
                project.optLong("updatedAt", 0L)
            )
        }
        val transactions = (0 until transactionArray.length()).map { index ->
            val transaction = transactionArray.getJSONObject(index)
            TransactionEntity(
                id = transaction.getString("id"),
                title = transaction.getString("title"),
                amountMinor = transaction.getLong("amountMinor"),
                type = transaction.getString("type"),
                category = transaction.getString("category"),
                noteText = transaction.optString("noteText", ""),
                occurredAt = transaction.getLong("occurredAt"),
                createdAt = transaction.optLong("createdAt", 0L),
                updatedAt = transaction.optLong("updatedAt", 0L)
            )
        }
        BackupSnapshot(notes, tasks, projects, transactions)
    } catch (error: BackupValidationException) {
        throw error
    } catch (_: Exception) {
        throw BackupValidationException("Invalid backup data: required fields are missing or malformed")
    }

    private fun toMarkdown(snapshot: BackupSnapshot): String = buildString {
        append("<!-- thoughtsdrafts-backup-v1:")
            .append(Base64.getEncoder().encodeToString(toJson(snapshot).toByteArray(Charsets.UTF_8)))
            .append(" -->\n\n")
        append("# ThoughtsDrafts backup\n\n")
        snapshot.notes.forEach { note ->
            append("## ").append(note.title.replace("\n", " "))
                .append("\n\n").append(note.body).append("\n\n_")
                .append(note.category)
                .append(if (note.pinned) " · Pinned" else "")
                .append(if (note.archived) " · Archived" else "")
                .append("_\n\n")
        }
        append("# Tasks\n\n")
        snapshot.tasks.forEach { task ->
            append("- [").append(if (task.completed) "x" else " ").append("] ")
                .append(task.title).append(" (priority ").append(task.priority).append(")\n")
        }
        append("\n# Transactions\n\n")
        snapshot.transactions.forEach { transaction ->
            append("- ").append(transaction.type).append(" · ")
                .append(transaction.title).append(" · ")
                .append(transaction.amountMinor).append(" minor units · ")
                .append(transaction.category).append("\n")
        }
    }

    private fun parseMarkdown(raw: String): BackupSnapshot {
        val marker = Regex("(?m)^<!-- thoughtsdrafts-backup-v1:([A-Za-z0-9+/=]+) -->$")
            .find(raw)?.groupValues?.get(1)
            ?: throw BackupValidationException("Markdown file is not a ThoughtsDrafts backup")
        return parseJson(Base64.getDecoder().decode(marker).toString(Charsets.UTF_8))
    }

    private fun validate(snapshot: BackupSnapshot) {
        if (
            snapshot.notes.any { it.id.isBlank() || it.title.isBlank() || it.category.isBlank() } ||
            snapshot.tasks.any { it.id.isBlank() || it.title.isBlank() || it.category.isBlank() || it.priority !in 0..3 } ||
            snapshot.projects.any { it.id.isBlank() || it.name.isBlank() } ||
            snapshot.transactions.any {
                it.id.isBlank() || it.title.isBlank() || it.amountMinor <= 0L ||
                    it.type !in setOf(TransactionEntity.TYPE_INCOME, TransactionEntity.TYPE_EXPENSE) ||
                    it.category !in TransactionEntity.CATEGORIES
            }
        ) {
            throw BackupValidationException("Backup contains an empty identifier/title/category or invalid transaction/task data")
        }
        if (
            snapshot.notes.map { it.id }.distinct().size != snapshot.notes.size ||
            snapshot.tasks.map { it.id }.distinct().size != snapshot.tasks.size ||
            snapshot.projects.map { it.id }.distinct().size != snapshot.projects.size ||
            snapshot.transactions.map { it.id }.distinct().size != snapshot.transactions.size
        ) {
            throw BackupValidationException("Backup contains duplicate record identifiers")
        }
    }
}

/** Versioned authenticated envelope for ordinary backups. Vault rows are not represented by BackupSnapshot. */
object EncryptedBackupCodec {
    private val magic = byteArrayOf(0x54, 0x44, 0x42, 0x4b)
    private const val VERSION: Byte = 1
    private const val ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128

    fun encrypt(plainText: ByteArray, passphrase: CharArray): ByteArray {
        requirePassphrase(passphrase)
        val salt = ByteArray(SALT_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { java.security.SecureRandom().nextBytes(it) }
        try {
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(javax.crypto.Cipher.ENCRYPT_MODE, deriveKey(passphrase, salt), javax.crypto.spec.GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(magic + byteArrayOf(VERSION))
            return magic + byteArrayOf(VERSION) + salt + nonce + cipher.doFinal(plainText)
        } finally {
            passphrase.fill('\u0000')
        }
    }

    fun decrypt(envelope: ByteArray, passphrase: CharArray): ByteArray {
        requirePassphrase(passphrase)
        try {
            val headerSize = magic.size + 1 + SALT_BYTES + NONCE_BYTES
            if (envelope.size < headerSize + TAG_BITS / 8 ||
                !envelope.copyOfRange(0, magic.size).contentEquals(magic) ||
                envelope[magic.size] != VERSION
            ) throw BackupValidationException("Unsupported or malformed encrypted backup")
            var offset = magic.size + 1
            val salt = envelope.copyOfRange(offset, offset + SALT_BYTES)
            offset += SALT_BYTES
            val nonce = envelope.copyOfRange(offset, offset + NONCE_BYTES)
            offset += NONCE_BYTES
            val cipher = javax.crypto.Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(javax.crypto.Cipher.DECRYPT_MODE, deriveKey(passphrase, salt), javax.crypto.spec.GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(magic + byteArrayOf(VERSION))
            return try {
                cipher.doFinal(envelope.copyOfRange(offset, envelope.size))
            } catch (_: javax.crypto.AEADBadTagException) {
                throw BackupValidationException("Passphrase is incorrect or encrypted backup integrity check failed")
            }
        } finally {
            passphrase.fill('\u0000')
        }
    }

    private fun deriveKey(passphrase: CharArray, salt: ByteArray): javax.crypto.SecretKey {
        val spec = javax.crypto.spec.PBEKeySpec(passphrase, salt, ITERATIONS, 256)
        return try {
            val raw = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            try {
                javax.crypto.spec.SecretKeySpec(raw, "AES")
            } finally {
                raw.fill(0)
            }
        } finally {
            spec.clearPassword()
        }
    }

    private fun requirePassphrase(passphrase: CharArray) {
        if (passphrase.size < 8) {
            passphrase.fill('\u0000')
            throw BackupValidationException("Passphrase must contain at least 8 characters")
        }
    }
}
