package com.marufallammahim.thoughtsdrafts.security
import com.marufallammahim.thoughtsdrafts.data.VaultDao
import com.marufallammahim.thoughtsdrafts.data.VaultNoteEntity
import java.util.UUID

interface VaultCipher { fun encrypt(plainText:ByteArray):String; fun decrypt(ciphertext:String):ByteArray }

class VaultRepository(private val dao:VaultDao,private val cipher:VaultCipher,private val session:VaultSession){
 suspend fun save(plainText:String,id:String=UUID.randomUUID().toString()){
  check(session.unlocked.value){"Vault is locked"}
  require(plainText.isNotBlank()){"Vault note cannot be empty"}
  val bytes=plainText.toByteArray(Charsets.UTF_8)
  try{val encrypted=cipher.encrypt(bytes);dao.upsertVaultNote(VaultNoteEntity(id,encrypted))}
  finally{bytes.fill(0)}
 }
 suspend fun read(id:String):String{
  check(session.unlocked.value){"Vault is locked"}
  val record=dao.getVaultNote(id)?:throw NoSuchElementException("Vault note not found")
  val bytes=cipher.decrypt(record.ciphertext)
  return try{String(bytes,Charsets.UTF_8)}finally{bytes.fill(0)}
 }
 suspend fun delete(id:String){check(session.unlocked.value){"Vault is locked"};dao.deleteVaultNote(id)}
}
