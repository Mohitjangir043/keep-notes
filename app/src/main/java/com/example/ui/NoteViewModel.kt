package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Note
import com.example.data.NoteDatabase
import com.example.data.NoteRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class SortOption {
    DATE_EDITED, DATE_CREATED, ALPHABETICAL
}

enum class LayoutStyle {
    GRID, LIST
}

enum class NoteCategory {
    ALL, PINNED, FAVORITES, ARCHIVED, TRASH
}

class NoteViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: NoteRepository
    private val prefs = application.getSharedPreferences("keep_notes_prefs", Context.MODE_PRIVATE)

    // State flows
    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(
        SortOption.valueOf(prefs.getString("sort_option", SortOption.DATE_EDITED.name) ?: SortOption.DATE_EDITED.name)
    )
    val sortOption = _sortOption.asStateFlow()

    private val _layoutStyle = MutableStateFlow(
        LayoutStyle.valueOf(prefs.getString("layout_style", LayoutStyle.GRID.name) ?: LayoutStyle.GRID.name)
    )
    val layoutStyle = _layoutStyle.asStateFlow()

    private val _selectedCategory = MutableStateFlow(NoteCategory.ALL)
    val selectedCategory = _selectedCategory.asStateFlow()

    private val _isDarkMode = MutableStateFlow(
        prefs.getBoolean("dark_mode", true) // Default to dark mode for a modern, sleek aesthetic!
    )
    val isDarkMode = _isDarkMode.asStateFlow()

    init {
        val database = NoteDatabase.getDatabase(application)
        repository = NoteRepository(database.noteDao())
    }

    // Source flows from database
    val activeNotesFlow = repository.activeNotes
    val archivedNotesFlow = repository.archivedNotes
    val trashedNotesFlow = repository.trashedNotes

    // Combined notes flow based on search, sort, and category
    val notesList: StateFlow<List<Note>> = combine(
        combine(activeNotesFlow, archivedNotesFlow, trashedNotesFlow) { active, archived, trashed ->
            Triple(active, archived, trashed)
        },
        searchQuery,
        sortOption,
        selectedCategory
    ) { activeTriple, query, sort, category ->
        val (active, archived, trashed) = activeTriple
        val baseList = when (category) {
            NoteCategory.ALL -> active
            NoteCategory.PINNED -> active.filter { it.isPinned }
            NoteCategory.FAVORITES -> active.filter { it.isFavorite }
            NoteCategory.ARCHIVED -> archived
            NoteCategory.TRASH -> trashed
        }

        val filteredList = if (query.trim().isEmpty()) {
            baseList
        } else {
            baseList.filter {
                it.title.contains(query, ignoreCase = true) ||
                        it.content.contains(query, ignoreCase = true)
            }
        }

        when (sort) {
            SortOption.DATE_EDITED -> filteredList.sortedByDescending { it.lastModifiedAt }
            SortOption.DATE_CREATED -> filteredList.sortedByDescending { it.createdAt }
            SortOption.ALPHABETICAL -> filteredList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.ifEmpty { "Untitled" } })
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Actions
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
        prefs.edit().putString("sort_option", option.name).apply()
    }

    fun setLayoutStyle(style: LayoutStyle) {
        _layoutStyle.value = style
        prefs.edit().putString("layout_style", style.name).apply()
    }

    fun setSelectedCategory(category: NoteCategory) {
        _selectedCategory.value = category
    }

    fun toggleDarkMode() {
        val newValue = !_isDarkMode.value
        _isDarkMode.value = newValue
        prefs.edit().putBoolean("dark_mode", newValue).apply()
    }

    // Note operations
    fun createEmptyNote(onComplete: (Int) -> Unit) {
        viewModelScope.launch {
            val newNote = Note(
                title = "",
                content = "",
                createdAt = System.currentTimeMillis(),
                lastModifiedAt = System.currentTimeMillis()
            )
            val id = repository.insertNote(newNote)
            onComplete(id.toInt())
        }
    }

    fun getNoteById(id: Int, onComplete: (Note?) -> Unit) {
        viewModelScope.launch {
            val note = repository.getNoteById(id)
            onComplete(note)
        }
    }

    fun saveNote(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun togglePin(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isPinned = !note.isPinned, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun toggleFavorite(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isFavorite = !note.isFavorite, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun toggleArchive(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isArchived = !note.isArchived, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun moveToTrash(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isTrashed = true, isPinned = false, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun restoreFromTrash(note: Note) {
        viewModelScope.launch {
            repository.updateNote(note.copy(isTrashed = false, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun deletePermanently(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
        }
    }

    fun updateNoteColor(note: Note, colorHex: String?) {
        viewModelScope.launch {
            repository.updateNote(note.copy(colorHex = colorHex, lastModifiedAt = System.currentTimeMillis()))
        }
    }

    fun duplicateNote(note: Note) {
        viewModelScope.launch {
            val duplicated = Note(
                title = if (note.title.isNotEmpty()) "${note.title} (Copy)" else "Copy",
                content = note.content,
                colorHex = note.colorHex,
                isFavorite = note.isFavorite,
                isPinned = false,
                isArchived = note.isArchived,
                isTrashed = false
            )
            repository.insertNote(duplicated)
        }
    }
}
