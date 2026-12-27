package com.marufallammahim.thoughtsdrafts.ui
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marufallammahim.thoughtsdrafts.data.BackupSnapshot
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.NotesRepository
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.security.VaultCrypto
import com.marufallammahim.thoughtsdrafts.security.VaultRepository
import com.marufallammahim.thoughtsdrafts.security.VaultSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val database = NotesDatabase.get(application)
    private val repository = NotesRepository(database.notesDao())
    private val vaultRepository = VaultRepository(database.vaultDao(), VaultCrypto(), VaultSession.appSession)
    private val query = MutableStateFlow("")
    val searchQuery = query
    val notes = query.flatMapLatest { text ->
        if (text.isBlank()) repository.observeNotes() else repository.searchNotes(text)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tasks = repository.observeTasks().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val vaultNotes = vaultRepository.observeDecryptedNotes().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun setSearchQuery(value: String) { query.value = value }
    fun saveNote(note: NoteEntity) = viewModelScope.launch { repository.saveNote(note) }
    fun deleteNote(id: String) = viewModelScope.launch {
        database.voiceMemoDao().observeForNote(id).first().forEach { memo ->
            File(memo.filePath).delete()
            database.voiceMemoDao().delete(memo.id)
        }
        repository.deleteNote(id)
    }
    fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean) = viewModelScope.launch { repository.updateNoteFlags(id, pinned, archived) }
    suspend fun exportSnapshot(): BackupSnapshot = repository.exportSnapshot()
    suspend fun restoreSnapshot(snapshot: BackupSnapshot) = repository.restoreSnapshot(snapshot)
    suspend fun saveVaultNote(text: String) = vaultRepository.save(text)
    suspend fun deleteVaultNote(id: String) = vaultRepository.delete(id)
    fun lockVault() = VaultSession.appSession.lock()
    fun saveTask(task: TaskEntity) = viewModelScope.launch { repository.saveTask(task) }
    fun setTaskCompleted(id: String, completed: Boolean) = viewModelScope.launch { repository.setTaskCompleted(id, completed) }
}