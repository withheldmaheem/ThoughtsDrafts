package com.marufallammahim.thoughtsdrafts.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.room.withTransaction
import androidx.lifecycle.viewModelScope
import com.marufallammahim.thoughtsdrafts.data.BackupSnapshot
import com.marufallammahim.thoughtsdrafts.data.BackupRestorePreview
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.NotesRepository
import com.marufallammahim.thoughtsdrafts.data.ProjectRepository
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import com.marufallammahim.thoughtsdrafts.data.TransactionEntity
import com.marufallammahim.thoughtsdrafts.data.VoiceMemoEntity
import com.marufallammahim.thoughtsdrafts.diagnostics.AppDiagnostics
import com.marufallammahim.thoughtsdrafts.media.ReminderScheduler
import com.marufallammahim.thoughtsdrafts.media.StickyNoteWidgetProvider
import com.marufallammahim.thoughtsdrafts.security.VaultCrypto
import com.marufallammahim.thoughtsdrafts.security.VaultRepository
import com.marufallammahim.thoughtsdrafts.security.VaultSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ContentStatus(val loading: Boolean = true, val error: String? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class NotesViewModel private constructor(
    application: Application,
    private val database: NotesDatabase,
    @Suppress("UNUSED_PARAMETER") marker: Unit
) : AndroidViewModel(application) {
    constructor(application: Application) : this(application, NotesDatabase.get(application), Unit)
    constructor(application: Application, database: NotesDatabase) : this(application, database, Unit)
    private val repository = NotesRepository(database.notesDao())
    private val projectRepository = ProjectRepository(database.projectDao(), database = database)
    private val vaultRepository = VaultRepository(database.vaultDao(), VaultCrypto(), VaultSession.appSession)
    private val reminderScheduler = ReminderScheduler(application.applicationContext)
    private val editorHistories = mutableStateMapOf<String, EditorTextHistory>()

    fun editorHistory(sessionId: String, initialText: String): EditorTextHistory =
        editorHistories.getOrPut(sessionId) { EditorTextHistory(initialText) }

    fun resetEditorHistory(sessionId: String, text: String) {
        editorHistories[sessionId] = EditorTextHistory(text)
    }

    fun pushEditorHistory(sessionId: String, text: String) {
        editorHistories[sessionId] = editorHistory(sessionId, text).push(text)
    }

    fun undoEditorHistory(sessionId: String, initialText: String): EditorTextHistory =
        editorHistory(sessionId, initialText).undo().also { editorHistories[sessionId] = it }

    fun redoEditorHistory(sessionId: String, initialText: String): EditorTextHistory =
        editorHistory(sessionId, initialText).redo().also { editorHistories[sessionId] = it }

    fun clearEditorHistory(sessionId: String) {
        editorHistories.remove(sessionId)
    }

    private val query = MutableStateFlow("")
    private val ftsEnabled = MutableStateFlow(true)
    private val notesStatusState = MutableStateFlow(ContentStatus())
    private val tasksStatusState = MutableStateFlow(ContentStatus())
    private val projectsStatusState = MutableStateFlow(ContentStatus())

    val searchQuery = query
    val notesStatus = notesStatusState
    val tasksStatus = tasksStatusState
    val projectsStatus = projectsStatusState

    val notes = combine(query, ftsEnabled) { text, enabled -> text to enabled }
        .flatMapLatest { (text, enabled) ->
            val startedAt = SystemClock.elapsedRealtimeNanos()
            val searchPath = when {
                text.isBlank() -> "OBSERVE_ALL"
                enabled -> "FTS"
                else -> "LIKE_FALLBACK"
            }
            val source = when {
                text.isBlank() -> repository.observeNotes()
                enabled -> repository.searchNotes(text)
                else -> repository.searchNotesLike(text)
            }
            var firstQueryResult = true
            source.distinctUntilChanged().onEach { results ->
                if (text.isNotBlank() && firstQueryResult) {
                    firstQueryResult = false
                    val elapsedMs = (SystemClock.elapsedRealtimeNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L
                    AppDiagnostics.recordSearchMetrics(searchPath, results.size, elapsedMs)
                }
            }.recoverNotesFlow { error ->
                AppDiagnostics.recordError("NotesViewModel", "Active notes flow failed", error)
                notesStatusState.value = ContentStatus(error = "Notes could not be loaded")
            }
        }.onStart { notesStatusState.value = ContentStatus(loading = true) }
        .onEach { notesStatusState.value = ContentStatus(loading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedNotes = combine(query, ftsEnabled) { text, enabled -> text to enabled }
        .flatMapLatest { (text, enabled) ->
            val source = when {
                text.isBlank() -> repository.observeArchivedNotes()
                enabled -> repository.searchNotes(text, includeArchived = true).map { notes -> notes.filter { it.archived } }
                else -> repository.searchNotesLike(text, includeArchived = true).map { notes -> notes.filter { it.archived } }
            }
            source.recoverNotesFlow { error ->
                AppDiagnostics.recordError("NotesViewModel", "Archived notes flow failed", error)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedProjects = projectRepository.observeArchivedProjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks = repository.observeTasks()
        .onStart { tasksStatusState.value = ContentStatus(loading = true) }
        .onEach { tasksStatusState.value = ContentStatus(loading = false) }
        .catch { tasksStatusState.value = ContentStatus(error = it.message ?: "Tasks could not be loaded") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val projects = projectRepository.observeProjects()
        .onStart { projectsStatusState.value = ContentStatus(loading = true) }
        .onEach { projectsStatusState.value = ContentStatus(loading = false) }
        .catch { projectsStatusState.value = ContentStatus(error = it.message ?: "Projects could not be loaded") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val vaultStatusState = MutableStateFlow(ContentStatus())
    val vaultStatus = vaultStatusState
    val vaultNotes = vaultRepository.observeDecryptedNotes()
        .onStart { vaultStatusState.value = ContentStatus(loading = true) }
        .onEach { vaultStatusState.value = ContentStatus(loading = false) }
        .catch { error ->
            vaultStatusState.value = ContentStatus(loading = false, error = "Vault notes could not be loaded")
            AppDiagnostics.recordError("NotesViewModel", "Vault notes flow failed", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSearchQuery(value: String) { query.value = value }
    fun setFtsEnabled(enabled: Boolean) { ftsEnabled.value = enabled }
    fun observeNoteById(id: String) = repository.observeNoteById(id)

    private fun syncReminder(note: NoteEntity) {
        if (note.archived || note.reminderAt == null) {
            reminderScheduler.cancelReminder(note.id)
        } else {
            reminderScheduler.scheduleReminder(note.id, note.title.ifBlank { "Note reminder" }, note.reminderAt)
        }
    }

    fun saveNote(note: NoteEntity) = viewModelScope.launch {
        repository.saveNote(note)
        syncReminder(note)
        StickyNoteWidgetProvider.refresh(getApplication())
    }

    suspend fun saveNoteAndWait(note: NoteEntity) {
        repository.saveNote(note)
        syncReminder(note)
        StickyNoteWidgetProvider.refresh(getApplication())
    }

    fun deleteNote(id: String) = viewModelScope.launch { deleteNoteAndWait(id) }

    suspend fun deleteNoteAndWait(id: String) {
        try {
            val memos = database.withTransaction {
                val attached = database.voiceMemoDao().getForNote(id)
                database.voiceMemoDao().deleteForNote(id)
                database.notesDao().deleteNote(id)
                attached
            }
            reminderScheduler.cancelReminder(id)
            StickyNoteWidgetProvider.refresh(getApplication())
            var cleanupFailed = false
            withContext(Dispatchers.IO) {
                memos.forEach { memo ->
                    val file = File(memo.filePath)
                    if (file.exists()) {
                        try { if (!file.delete()) cleanupFailed = true } catch (_: Exception) { cleanupFailed = true }
                    }
                }
            }
            notesStatusState.value = if (cleanupFailed) ContentStatus(loading = false, error = "Note deleted, but a voice memo file could not be removed") else ContentStatus(loading = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            notesStatusState.value = ContentStatus(loading = false, error = error.message ?: "Note could not be deleted")
            throw error
        }
    }

    fun unarchiveNote(id: String) = viewModelScope.launch {
        repository.unarchiveNote(id)
        database.notesDao().getNote(id)?.let(::syncReminder)
        StickyNoteWidgetProvider.refresh(getApplication())
    }

    suspend fun saveNotesBatch(notes: List<NoteEntity>) {
        notes.forEach { note ->
            repository.saveNote(note)
            syncReminder(note)
        }
        StickyNoteWidgetProvider.refresh(getApplication())
    }

    fun updateNoteFlags(id: String, pinned: Boolean, archived: Boolean) =
        viewModelScope.launch {
            repository.updateNoteFlags(id, pinned, archived)
            database.notesDao().getNote(id)?.let(::syncReminder)
            StickyNoteWidgetProvider.refresh(getApplication())
        }

    fun observeTransactions(startMillis: Long, endMillis: Long) =
        database.transactionDao().observeByMonth(startMillis, endMillis)

    fun observeTransactionSum(startMillis: Long, endMillis: Long, type: String) =
        database.transactionDao().observeSumByType(startMillis, endMillis, type)

    suspend fun getTransaction(id: String) = database.transactionDao().getById(id)
    fun saveTransaction(entity: TransactionEntity) = viewModelScope.launch {
        database.transactionDao().upsert(entity)
    }
    suspend fun saveTransactionAndWait(entity: TransactionEntity) =
        database.transactionDao().upsert(entity)
    fun deleteTransaction(id: String) = viewModelScope.launch {
        database.transactionDao().delete(id)
    }
    suspend fun deleteTransactionAndWait(id: String) =
        database.transactionDao().delete(id)

    suspend fun exportSnapshot(): BackupSnapshot {
        val snapshot = repository.exportSnapshot(projectRepository.exportProjects())
        return snapshot.copy(
            notes = snapshot.notes.map { note ->
                note.copy(title = NotePresentation.homeCardTitle(note.title, note.body))
            },
            transactions = database.transactionDao().getAll()
        )
    }

    suspend fun previewRestore(snapshot: BackupSnapshot): BackupRestorePreview =
        repository.previewRestore(
            snapshot = snapshot,
            existingProjects = projectRepository.exportProjects(),
            existingTransactions = database.transactionDao().getAll()
        )

    suspend fun restoreSnapshot(snapshot: BackupSnapshot) {
        database.withTransaction {
            database.projectDao().upsertProjects(snapshot.projects)
            database.notesDao().upsertNotes(snapshot.notes)
            database.notesDao().upsertTasks(snapshot.tasks)
            database.transactionDao().upsertAll(snapshot.transactions)
        }
        val now = System.currentTimeMillis()
        snapshot.notes.forEach { note ->
            if (!note.archived && note.reminderAt != null && note.reminderAt > now) syncReminder(note)
            else reminderScheduler.cancelReminder(note.id)
        }
        StickyNoteWidgetProvider.refresh(getApplication())
    }

    suspend fun saveVaultNote(text: String, id: String? = null) =
        vaultRepository.save(text, id ?: java.util.UUID.randomUUID().toString())
    suspend fun deleteVaultNote(id: String) = vaultRepository.delete(id)
    fun lockVault() = VaultSession.appSession.lock()

    fun saveTask(task: TaskEntity) = viewModelScope.launch { repository.saveTask(task) }
    fun deleteTask(id: String) = viewModelScope.launch { repository.deleteTask(id) }
    fun setTaskCompleted(id: String, completed: Boolean) =
        viewModelScope.launch { repository.setTaskCompleted(id, completed) }

    fun observeActiveNoteCount(projectId: String) = projectRepository.observeActiveNoteCount(projectId)
    fun unarchiveProject(id: String) = viewModelScope.launch { projectRepository.unarchive(id) }
    fun createProject(name: String) = viewModelScope.launch { projectRepository.create(name) }
    fun renameProject(id: String, name: String) = viewModelScope.launch { projectRepository.rename(id, name) }
    fun archiveProject(id: String) = viewModelScope.launch { projectRepository.archive(id) }
    fun deleteProject(id: String) = viewModelScope.launch { projectRepository.delete(id) }

    fun observeVoiceMemos(noteId: String) = database.voiceMemoDao().observeForNote(noteId)
    fun saveVoiceMemo(noteId: String, path: String) = viewModelScope.launch { saveVoiceMemoAndWait(noteId, path) }
    suspend fun saveVoiceMemoAndWait(noteId: String, path: String): Boolean {
        if (database.notesDao().getNote(noteId) == null) {
            File(path).delete()
            return false
        }
        database.voiceMemoDao().upsert(VoiceMemoEntity(java.util.UUID.randomUUID().toString(), noteId, path))
        return true
    }
    fun deleteVoiceMemo(id: String) = viewModelScope.launch {
        database.voiceMemoDao().get(id)?.let { File(it.filePath).delete() }
        database.voiceMemoDao().delete(id)
    }
}
