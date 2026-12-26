package com.marufallammahim.thoughtsdrafts.data
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest{
 private val snapshot=BackupSnapshot(
  notes=listOf(NoteEntity("n1","বাংলা note","line 1\nline 2","Idea",pinned=true,createdAt=10,updatedAt=20)),
  tasks=listOf(TaskEntity("t1","Finish backup",completed=true,priority=3,category="Work",updatedAt=30))
 )
 @Test fun jsonRoundTripPreservesNotesAndTasks(){
  val restored=BackupCodec.decode(BackupCodec.encode(snapshot,BackupFormat.JSON),BackupFormat.JSON)
  assertEquals(snapshot,restored)
 }
 @Test fun markdownRoundTripPreservesStructuredPayload(){
  val restored=BackupCodec.decode(BackupCodec.encode(snapshot,BackupFormat.MARKDOWN),BackupFormat.MARKDOWN)
  assertEquals(snapshot,restored)
 }
 @Test fun zipRoundTripPreservesStructuredPayload(){
  val restored=BackupCodec.decode(BackupCodec.encode(snapshot,BackupFormat.ZIP),BackupFormat.ZIP)
  assertEquals(snapshot,restored)
 }
 @Test fun rejectsUnknownVersion(){
  val invalid="""{"format":"thoughtsdrafts","version":99,"notes":[],"tasks":[]}""".toByteArray()
  assertThrows(BackupValidationException::class.java){BackupCodec.decode(invalid,BackupFormat.JSON)}
 }
 @Test fun rejectsMalformedJson(){
  assertThrows(BackupValidationException::class.java){BackupCodec.decode("{".toByteArray(),BackupFormat.JSON)}
 }
 @Test fun rejectsInvalidPriorityBeforeExport(){
  val invalid=snapshot.copy(tasks=listOf(snapshot.tasks.first().copy(priority=9)))
  assertThrows(BackupValidationException::class.java){BackupCodec.encode(invalid,BackupFormat.JSON)}
 }
 @Test fun rejectsMarkdownWithoutBackupMetadata(){
  assertThrows(BackupValidationException::class.java){BackupCodec.decode("# notes".toByteArray(),BackupFormat.MARKDOWN)}
 }
}
