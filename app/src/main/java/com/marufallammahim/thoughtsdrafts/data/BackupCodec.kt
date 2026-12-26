package com.marufallammahim.thoughtsdrafts.data
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupSnapshot(val notes:List<NoteEntity>,val tasks:List<TaskEntity>)
enum class BackupFormat{MARKDOWN,JSON,ZIP}
class BackupValidationException(message:String):IllegalArgumentException(message)

object BackupCodec{
 private const val VERSION=1
 private const val JSON_ENTRY="thoughtsdrafts.json"
 fun encode(snapshot:BackupSnapshot,format:BackupFormat):ByteArray{
  validate(snapshot)
  return when(format){
   BackupFormat.JSON->toJson(snapshot).toByteArray(Charsets.UTF_8)
   BackupFormat.MARKDOWN->toMarkdown(snapshot).toByteArray(Charsets.UTF_8)
   BackupFormat.ZIP->ByteArrayOutputStream().use{bytes->ZipOutputStream(bytes).use{zip->
    zip.putNextEntry(ZipEntry(JSON_ENTRY));zip.write(toJson(snapshot).toByteArray(Charsets.UTF_8));zip.closeEntry()
    zip.putNextEntry(ZipEntry("thoughtsdrafts.md"));zip.write(toMarkdown(snapshot).toByteArray(Charsets.UTF_8));zip.closeEntry()
   };bytes.toByteArray()}
  }
 }
 fun decode(bytes:ByteArray,format:BackupFormat):BackupSnapshot{
  val snapshot=when(format){
   BackupFormat.JSON->parseJson(bytes.toString(Charsets.UTF_8))
   BackupFormat.MARKDOWN->parseMarkdown(bytes.toString(Charsets.UTF_8))
   BackupFormat.ZIP->{
    var json:ByteArray?=null
    ZipInputStream(ByteArrayInputStream(bytes)).use{zip->while(true){val entry=zip.nextEntry?:break
     if(entry.name==JSON_ENTRY){if(json!=null)throw BackupValidationException("Duplicate backup data entry");json=zip.readBytes()}
     zip.closeEntry()
    }}
    parseJson(json?.toString(Charsets.UTF_8)?:throw BackupValidationException("ZIP backup is missing $JSON_ENTRY"))
   }
  }
  validate(snapshot);return snapshot
 }
 private fun toJson(s:BackupSnapshot):String{
  val root=JSONObject().put("format","thoughtsdrafts").put("version",VERSION)
  val ns=JSONArray()
  s.notes.forEach{n->ns.put(JSONObject().put("id",n.id).put("title",n.title).put("body",n.body).put("category",n.category).put("projectId",n.projectId?:JSONObject.NULL).put("pinned",n.pinned).put("archived",n.archived).put("createdAt",n.createdAt).put("updatedAt",n.updatedAt))}
  val ts=JSONArray()
  s.tasks.forEach{t->ts.put(JSONObject().put("id",t.id).put("title",t.title).put("completed",t.completed).put("priority",t.priority).put("dueAt",t.dueAt?:JSONObject.NULL).put("category",t.category).put("updatedAt",t.updatedAt))}
  return root.put("notes",ns).put("tasks",ts).toString()
 }
 private fun parseJson(raw:String):BackupSnapshot=try{
  val root=JSONObject(raw)
  if(root.getString("format")!="thoughtsdrafts"||root.getInt("version")!=VERSION)throw BackupValidationException("Unsupported backup format or version")
  val ns=root.getJSONArray("notes");val ts=root.getJSONArray("tasks")
  val notes=(0 until ns.length()).map{i->val n=ns.getJSONObject(i);NoteEntity(n.getString("id"),n.getString("title"),n.getString("body"),n.getString("category"),if(n.isNull("projectId"))null else n.getString("projectId"),n.getBoolean("pinned"),n.getBoolean("archived"),n.getLong("createdAt"),n.getLong("updatedAt"))}
  val tasks=(0 until ts.length()).map{i->val t=ts.getJSONObject(i);TaskEntity(t.getString("id"),t.getString("title"),t.getBoolean("completed"),t.getInt("priority"),if(t.isNull("dueAt"))null else t.getLong("dueAt"),t.getString("category"),t.getLong("updatedAt"))}
  BackupSnapshot(notes,tasks)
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
  if(s.notes.any{it.id.isBlank()||it.title.isBlank()||it.category.isBlank()}||s.tasks.any{it.id.isBlank()||it.title.isBlank()||it.category.isBlank()||it.priority !in 0..3})
   throw BackupValidationException("Backup contains an empty identifier/title/category or invalid task priority")
  if(s.notes.map{it.id}.distinct().size!=s.notes.size||s.tasks.map{it.id}.distinct().size!=s.tasks.size)
   throw BackupValidationException("Backup contains duplicate record identifiers")
 }
}
