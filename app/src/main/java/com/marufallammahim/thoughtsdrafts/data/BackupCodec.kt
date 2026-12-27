package com.marufallammahim.thoughtsdrafts.data
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSnapshot(val notes:List<NoteEntity>,val tasks:List<TaskEntity>,val projects:List<ProjectEntity> = emptyList())
enum class BackupFormat{MARKDOWN,JSON,ZIP}
class BackupValidationException(message:String):IllegalArgumentException(message)

object BackupCodec{
 private const val VERSION=1
 private const val JSON_ENTRY="thoughtsdrafts.json"
 private const val MARKDOWN_ENTRY="thoughtsdrafts.md"
 private const val MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES=16L*1024*1024
 private const val MAX_ZIP_TOTAL_UNCOMPRESSED_BYTES=24L*1024*1024
 fun encode(snapshot:BackupSnapshot,format:BackupFormat):ByteArray{
  validate(snapshot)
  return when(format){
   BackupFormat.JSON->toJson(snapshot).toByteArray(Charsets.UTF_8)
   BackupFormat.MARKDOWN->toMarkdown(snapshot).toByteArray(Charsets.UTF_8)
   BackupFormat.ZIP->ByteArrayOutputStream().use{bytes->ZipOutputStream(bytes).use{zip->
    zip.putNextEntry(ZipEntry(JSON_ENTRY));zip.write(toJson(snapshot).toByteArray(Charsets.UTF_8));zip.closeEntry()
    zip.putNextEntry(ZipEntry(MARKDOWN_ENTRY));zip.write(toMarkdown(snapshot).toByteArray(Charsets.UTF_8));zip.closeEntry()
   };bytes.toByteArray()}
  }
 }
 fun decode(bytes:ByteArray,format:BackupFormat):BackupSnapshot{
  val snapshot=when(format){
   BackupFormat.JSON->parseJson(bytes.toString(Charsets.UTF_8))
   BackupFormat.MARKDOWN->parseMarkdown(bytes.toString(Charsets.UTF_8))
   BackupFormat.ZIP->decodeZip(bytes)
  }
  validate(snapshot);return snapshot
 }
 private fun decodeZip(bytes:ByteArray):BackupSnapshot{
  var json:ByteArray?=null
  var totalUncompressedBytes=0L
  val seenEntries=mutableSetOf<String>()
  ZipInputStream(ByteArrayInputStream(bytes)).use{zip->
   while(true){
    val entry=zip.nextEntry?:break
    if(entry.isDirectory||entry.name !in setOf(JSON_ENTRY,MARKDOWN_ENTRY))
     throw BackupValidationException("ZIP backup contains an unsupported entry")
    if(!seenEntries.add(entry.name))
     throw BackupValidationException("ZIP backup contains a duplicate entry")
    if(entry.size>MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES)
     throw BackupValidationException("ZIP backup entry exceeds the 16 MiB uncompressed limit")
    val captureJson=entry.name==JSON_ENTRY
    val output=if(captureJson)ByteArrayOutputStream() else null
    val buffer=ByteArray(8192)
    var entryUncompressedBytes=0L
    while(true){
     val count=zip.read(buffer)
     if(count<0)break
     if(count==0)continue
     entryUncompressedBytes+=count.toLong()
     totalUncompressedBytes+=count.toLong()
     if(entryUncompressedBytes>MAX_ZIP_ENTRY_UNCOMPRESSED_BYTES||totalUncompressedBytes>MAX_ZIP_TOTAL_UNCOMPRESSED_BYTES)
      throw BackupValidationException("ZIP backup exceeds the uncompressed size limit")
     output?.write(buffer,0,count)
    }
    if(entry.size>=0&&entry.size!=entryUncompressedBytes)
     throw BackupValidationException("ZIP backup entry size does not match its contents")
    if(captureJson)json=output?.toByteArray()
    zip.closeEntry()
   }
  }
  return parseJson(json?.toString(Charsets.UTF_8)?:throw BackupValidationException("ZIP backup is missing $JSON_ENTRY"))
 }
 private fun toJson(s:BackupSnapshot):String{
  val root=JSONObject().put("format","thoughtsdrafts").put("version",VERSION)
  val ns=JSONArray()
  s.notes.forEach{n->ns.put(JSONObject().put("id",n.id).put("title",n.title).put("body",n.body).put("category",n.category).put("projectId",n.projectId?:JSONObject.NULL).put("pinned",n.pinned).put("archived",n.archived).put("createdAt",n.createdAt).put("updatedAt",n.updatedAt).put("tags",n.tags))}
  val ts=JSONArray()
  s.tasks.forEach{t->ts.put(JSONObject().put("id",t.id).put("title",t.title).put("completed",t.completed).put("priority",t.priority).put("dueAt",t.dueAt?:JSONObject.NULL).put("category",t.category).put("updatedAt",t.updatedAt))}
  val ps=JSONArray()
  s.projects.forEach{p->ps.put(JSONObject().put("id",p.id).put("name",p.name).put("archived",p.archived).put("createdAt",p.createdAt).put("updatedAt",p.updatedAt))}
  return root.put("notes",ns).put("tasks",ts).put("projects",ps).toString()
 }
 private fun parseJson(raw:String):BackupSnapshot=try{
  val root=JSONObject(raw)
  if(root.getString("format")!="thoughtsdrafts"||root.getInt("version")!=VERSION)throw BackupValidationException("Unsupported backup format or version")
  val ns=root.getJSONArray("notes");val ts=root.getJSONArray("tasks");val ps=root.optJSONArray("projects")?:JSONArray()
  val notes=(0 until ns.length()).map{i->val n=ns.getJSONObject(i);NoteEntity(n.getString("id"),n.getString("title"),n.getString("body"),n.getString("category"),if(n.isNull("projectId"))null else n.getString("projectId"),n.getBoolean("pinned"),n.getBoolean("archived"),n.getLong("createdAt"),n.getLong("updatedAt"),n.optString("tags", ""))}
  val tasks=(0 until ts.length()).map{i->val t=ts.getJSONObject(i);TaskEntity(t.getString("id"),t.getString("title"),t.getBoolean("completed"),t.getInt("priority"),if(t.isNull("dueAt"))null else t.getLong("dueAt"),t.getString("category"),t.getLong("updatedAt"))}
  val projects=(0 until ps.length()).map{i->val p=ps.getJSONObject(i);ProjectEntity(p.getString("id"),p.getString("name"),p.optBoolean("archived",false),p.optLong("createdAt",0L),p.optLong("updatedAt",0L))}
  BackupSnapshot(notes,tasks,projects)
 }catch(e:BackupValidationException){throw e}catch(e:Exception){throw BackupValidationException("Invalid backup data: required fields are missing or malformed")}
 private fun toMarkdown(s:BackupSnapshot):String=buildString{
  append("<!-- thoughtsdrafts-backup-v1:").append(Base64.getEncoder().encodeToString(toJson(s).toByteArray(Charsets.UTF_8))).append(" -->\n\n")
  append("# ThoughtsDrafts backup\n\n")
  s.notes.forEach{n->append("## ").append(n.title.replace("\n"," ")).append("\n\n").append(n.body).append("\n\n_").append(n.category).append(if(n.pinned)" · Pinned" else "").append(if(n.archived)" · Archived" else "").append("_\n\n")}
  append("# Tasks\n\n")
  s.tasks.forEach{t->append("- [").append(if(t.completed)"x" else " ").append("] ").append(t.title).append(" (priority ").append(t.priority).append(")\n")}
 }
 private fun parseMarkdown(raw:String):BackupSnapshot{
  val marker=Regex("(?m)^<!-- thoughtsdrafts-backup-v1:([A-Za-z0-9+/=]+) -->$").find(raw)?.groupValues?.get(1)
   ?:throw BackupValidationException("Markdown file is not a ThoughtsDrafts backup")
  return parseJson(Base64.getDecoder().decode(marker).toString(Charsets.UTF_8))
 }
 private fun validate(s:BackupSnapshot){
  if(s.notes.any{it.id.isBlank()||it.title.isBlank()||it.category.isBlank()}||s.tasks.any{it.id.isBlank()||it.title.isBlank()||it.category.isBlank()||it.priority !in 0..3}||s.projects.any{it.id.isBlank()||it.name.isBlank()})
   throw BackupValidationException("Backup contains an empty identifier/title/category or invalid task priority")
  if(s.notes.map{it.id}.distinct().size!=s.notes.size||s.tasks.map{it.id}.distinct().size!=s.tasks.size||s.projects.map{it.id}.distinct().size!=s.projects.size)
   throw BackupValidationException("Backup contains duplicate record identifiers")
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
            try { javax.crypto.spec.SecretKeySpec(raw, "AES") } finally { raw.fill(0) }
        } finally { spec.clearPassword() }
    }

    private fun requirePassphrase(passphrase: CharArray) {
        if (passphrase.size < 8) {
            passphrase.fill('\u0000')
            throw BackupValidationException("Passphrase must contain at least 8 characters")
        }
    }
}
