package com.marufallammahim.thoughtsdrafts.data
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupCodecTest{
 private val snapshot=BackupSnapshot(
  notes=listOf(NoteEntity("n1","বাংলা note","line 1\nline 2","Idea",projectId="p1",pinned=true,createdAt=10,updatedAt=20,tags="journal, personal")),
  tasks=listOf(TaskEntity("t1","Finish backup",completed=true,priority=3,category="Work",updatedAt=30)),
  projects=listOf(ProjectEntity("p1","Research",archived=true,createdAt=5,updatedAt=15))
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
 @Test fun legacyV1BackupWithoutProjectsStillRestores(){
  val legacy="""{"format":"thoughtsdrafts","version":1,"notes":[],"tasks":[]}""".toByteArray()
  assertEquals(BackupSnapshot(emptyList(),emptyList()),BackupCodec.decode(legacy,BackupFormat.JSON))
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
 @Test fun rejectsZipEntryWhoseDeclaredUncompressedSizeExceedsLimit(){
  val payload=ByteArray(16*1024*1024+1)
  val checksum=CRC32().apply{update(payload)}
  val archive=ByteArrayOutputStream().use{out->ZipOutputStream(out).use{zip->
   val entry=ZipEntry("thoughtsdrafts.json").apply{method=ZipEntry.STORED;size=payload.size.toLong();compressedSize=payload.size.toLong();crc=checksum.value}
   zip.putNextEntry(entry);zip.write(payload);zip.closeEntry()
  };out.toByteArray()}
  assertThrows(BackupValidationException::class.java){BackupCodec.decode(archive,BackupFormat.ZIP)}
 }
 @Test fun rejectsUnsupportedZipEntries(){
  val archive=ByteArrayOutputStream().use{out->ZipOutputStream(out).use{zip->
   zip.putNextEntry(ZipEntry("../outside.json"));zip.write("{}".toByteArray());zip.closeEntry()
  };out.toByteArray()}
  assertThrows(BackupValidationException::class.java){BackupCodec.decode(archive,BackupFormat.ZIP)}
 }


    @Test fun encryptedJsonRoundTripPreservesSnapshot() {
        val encrypted = EncryptedBackupCodec.encrypt(BackupCodec.encode(snapshot, BackupFormat.JSON), "correct horse battery".toCharArray())
        val plain = EncryptedBackupCodec.decrypt(encrypted, "correct horse battery".toCharArray())
        assertEquals(snapshot, BackupCodec.decode(plain, BackupFormat.JSON))
    }

    @Test fun encryptedBackupRejectsWrongPassphraseAndTampering() {
        val encrypted = EncryptedBackupCodec.encrypt(BackupCodec.encode(snapshot, BackupFormat.JSON), "correct horse battery".toCharArray())
        assertThrows(BackupValidationException::class.java) { EncryptedBackupCodec.decrypt(encrypted, "incorrect passphrase".toCharArray()) }
        val tampered = encrypted.copyOf().also { it[it.lastIndex] = (it.last().toInt() xor 1).toByte() }
        assertThrows(BackupValidationException::class.java) { EncryptedBackupCodec.decrypt(tampered, "correct horse battery".toCharArray()) }
    }

    @Test fun encryptedBackupRejectsShortPassphrase() {
        assertThrows(BackupValidationException::class.java) { EncryptedBackupCodec.encrypt(byteArrayOf(1, 2), "short".toCharArray()) }
    }

}
