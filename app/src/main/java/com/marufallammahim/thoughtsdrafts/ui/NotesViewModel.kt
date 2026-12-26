package com.marufallammahim.thoughtsdrafts.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.marufallammahim.thoughtsdrafts.data.NoteEntity
import com.marufallammahim.thoughtsdrafts.data.NotesDatabase
import com.marufallammahim.thoughtsdrafts.data.NotesRepository
import com.marufallammahim.thoughtsdrafts.data.TaskEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = NotesRepository(NotesDatabase.get(application).notesDao())
    private val query = MutableStateFlow("")

    val searchQuery = query
    val notes = combine(repository.observeNotes(), query) { all, text ->
        if (text.isBlank()) all else all.filter {
            it.title.contains(text, ignoreCase = true) || it.body.contains(text, ignoreCase = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tasks = repository.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSearchQuery(value: String) { query.value = value }

    fun saveNote(note: NoteEntity) = viewModelScope.launch { repository.saveNote(note) }
    fun deleteNote(id: String) = viewModelScope.launch { repository.deleteNote(id) }
    fun saveTask(task: TaskEntity) = viewModelScope.launch { repository.saveTask(task) }
    fun setTaskCompleted(id: String, completed: Boolean) =
        viewModelScope.launch { repository.setTaskCompleted(id, completed) }
}
