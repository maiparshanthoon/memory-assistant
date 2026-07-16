package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MemoryDatabase
import com.example.data.local.MemoryNote
import com.example.data.local.TodoTask
import com.example.data.repository.MemoryRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatMessage(
    val sender: String, // "user" or "assistant"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SyncState(
    val isSyncing: Boolean = false,
    val lastSyncedTime: Long? = null,
    val status: String = "Offline storage synced with local database."
)

class MemoryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MemoryRepository
    
    // --- Local DB Observables ---
    val allNotes: StateFlow<List<MemoryNote>>
    val allTasks: StateFlow<List<TodoTask>>

    // --- Search State ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _aiSearchActive = MutableStateFlow(false)
    val aiSearchActive: StateFlow<Boolean> = _aiSearchActive.asStateFlow()

    private val _matchedNoteIds = MutableStateFlow<List<Int>?>(null)
    val matchedNoteIds: StateFlow<List<Int>?> = _matchedNoteIds.asStateFlow()

    // --- Voice Recording Simulation State ---
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()
    
    private val _recordingSeconds = MutableStateFlow(0)
    val recordingSeconds: StateFlow<Int> = _recordingSeconds.asStateFlow()

    // --- OCR State ---
    private val _ocrProgress = MutableStateFlow(false)
    val ocrProgress: StateFlow<Boolean> = _ocrProgress.asStateFlow()

    private val _ocrResult = MutableStateFlow<String?>(null)
    val ocrResult: StateFlow<String?> = _ocrResult.asStateFlow()

    // --- AI Assistant State ---
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage("assistant", "Hello! I am your Personal Memory Assistant. How can I help you today? You can type natural commands like:\n• 'Create a shopping note for a laptop'\n• 'Remind me to do Chemistry Homework tomorrow'\n• 'Show unfinished tasks'\n• 'Show notes about shoes'")
        )
    )
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    private val _assistantLoading = MutableStateFlow(false)
    val assistantLoading: StateFlow<Boolean> = _assistantLoading.asStateFlow()

    // --- PIN & Security State ---
    private val _isLocked = MutableStateFlow(false) // Toggle to true to lock initially if PIN is set
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _appPin = MutableStateFlow("1234") // Default PIN for demo
    val appPin: StateFlow<String> = _appPin.asStateFlow()

    private val _isPinEnabled = MutableStateFlow(false)
    val isPinEnabled: StateFlow<Boolean> = _isPinEnabled.asStateFlow()

    // --- Cloud Sync State ---
    private val _syncState = MutableStateFlow(SyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        val database = MemoryDatabase.getDatabase(application)
        repository = MemoryRepository(database.memoryDao())
        
        allNotes = repository.allNotes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        allTasks = repository.allTasks.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
    }

    // --- Notes CRUD ---
    fun saveNote(note: MemoryNote) {
        viewModelScope.launch {
            repository.saveNote(note)
        }
    }

    fun deleteNote(note: MemoryNote) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun deleteNoteById(id: Int) {
        viewModelScope.launch {
            repository.deleteNoteById(id)
        }
    }

    fun toggleFavorite(note: MemoryNote) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isFavorite = !note.isFavorite, dateUpdated = System.currentTimeMillis()))
        }
    }

    fun togglePin(note: MemoryNote) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isPinned = !note.isPinned, dateUpdated = System.currentTimeMillis()))
        }
    }

    fun toggleArchive(note: MemoryNote) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isArchived = !note.isArchived, dateUpdated = System.currentTimeMillis()))
        }
    }

    fun toggleBoughtStatus(note: MemoryNote) {
        viewModelScope.launch {
            repository.saveNote(note.copy(isBought = !note.isBought, dateUpdated = System.currentTimeMillis()))
        }
    }

    // --- Tasks CRUD ---
    fun saveTask(task: TodoTask) {
        viewModelScope.launch {
            repository.saveTask(task)
        }
    }

    fun deleteTask(task: TodoTask) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun deleteTaskById(id: Int) {
        viewModelScope.launch {
            repository.deleteTaskById(id)
        }
    }

    fun toggleTaskCompleted(task: TodoTask) {
        viewModelScope.launch {
            repository.saveTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    // --- Search Actions ---
    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isEmpty()) {
            _matchedNoteIds.value = null
            _aiSearchActive.value = false
        }
    }

    fun performAISearch() {
        val query = _searchQuery.value
        if (query.isBlank()) return
        
        viewModelScope.launch {
            _aiSearchActive.value = true
            val results = repository.performAISearch(query, allNotes.value)
            _matchedNoteIds.value = results
            _aiSearchActive.value = false
        }
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _matchedNoteIds.value = null
        _aiSearchActive.value = false
    }

    // --- Voice Recording Simulation ---
    private var recordJob: kotlinx.coroutines.Job? = null
    fun startRecording() {
        _isRecording.value = true
        _recordingSeconds.value = 0
        recordJob = viewModelScope.launch {
            while (_isRecording.value) {
                delay(1000)
                _recordingSeconds.value += 1
            }
        }
    }

    fun stopRecording(transcriptPreset: String? = null): String {
        _isRecording.value = false
        recordJob?.cancel()
        val duration = _recordingSeconds.value
        _recordingSeconds.value = 0
        return transcriptPreset ?: "Recorded audio note for $duration seconds."
    }

    // --- AI Speech Parsing ---
    fun parseVoiceSpeech(speechText: String, onParsed: (Map<String, Any?>) -> Unit) {
        viewModelScope.launch {
            val details = repository.parseNaturalSpeech(speechText)
            if (details != null) {
                onParsed(details)
            }
        }
    }

    // --- AI OCR (Image to Text) ---
    fun extractTextFromImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _ocrProgress.value = true
            _ocrResult.value = null
            val ocrText = repository.performOCR(bitmap)
            _ocrResult.value = ocrText
            _ocrProgress.value = false
        }
    }

    fun clearOcrResult() {
        _ocrResult.value = null
    }

    // --- AI Assistant Chat ---
    fun sendAssistantMessage(text: String) {
        if (text.isBlank()) return
        
        val userMsg = ChatMessage("user", text)
        _chatHistory.value = _chatHistory.value + userMsg
        
        viewModelScope.launch {
            _assistantLoading.value = true
            val response = repository.executeAssistantCommand(text, allNotes.value, allTasks.value)
            
            _chatHistory.value = _chatHistory.value + ChatMessage("assistant", response.reply)
            
            // Execute JSON structural actions if returned
            response.action?.let { actionMap ->
                executeAction(actionMap)
            }
            _assistantLoading.value = false
        }
    }

    private suspend fun executeAction(actionMap: Map<String, Any?>) {
        try {
            val actionType = actionMap["action"] as? String ?: return
            if (actionType == "CREATE_NOTE") {
                val title = actionMap["title"] as? String ?: "AI Note"
                val description = actionMap["description"] as? String ?: ""
                val type = actionMap["type"] as? String ?: "SMART"
                val category = actionMap["category"] as? String ?: "AI"
                val price = (actionMap["price"] as? Number)?.toDouble()
                val storeName = actionMap["storeName"] as? String
                val priority = actionMap["priority"] as? String ?: "MEDIUM"
                val homeworkSubject = actionMap["homeworkSubject"] as? String
                
                val newNote = MemoryNote(
                    title = title,
                    description = description,
                    type = type,
                    category = category,
                    price = price,
                    storeName = storeName,
                    priority = priority,
                    homeworkSubject = homeworkSubject,
                    dateCreated = System.currentTimeMillis(),
                    dateUpdated = System.currentTimeMillis()
                )
                repository.saveNote(newNote)
            } else if (actionType == "CREATE_TASK") {
                val title = actionMap["title"] as? String ?: "AI Task"
                val description = actionMap["description"] as? String ?: ""
                val type = actionMap["type"] as? String ?: "DAILY"
                val priority = actionMap["priority"] as? String ?: "MEDIUM"
                
                val newTask = TodoTask(
                    title = title,
                    description = description,
                    type = type,
                    priority = priority,
                    dateCreated = System.currentTimeMillis()
                )
                repository.saveTask(newTask)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun clearChat() {
        _chatHistory.value = listOf(
            ChatMessage("assistant", "Hello! I am your Personal Memory Assistant. How can I help you today?")
        )
    }

    // --- PIN & Security ---
    fun togglePinSecurity(enable: Boolean, pin: String) {
        _isPinEnabled.value = enable
        _appPin.value = pin
    }

    fun lockApp() {
        if (_isPinEnabled.value) {
            _isLocked.value = true
        }
    }

    fun unlockApp(pin: String): Boolean {
        return if (pin == _appPin.value) {
            _isLocked.value = false
            true
        } else {
            false
        }
    }

    // --- Cloud Sync ---
    fun triggerCloudSync() {
        viewModelScope.launch {
            _syncState.value = _syncState.value.copy(isSyncing = true, status = "Syncing local memory indexes to cloud...")
            delay(2000) // Simulate network delay
            _syncState.value = SyncState(
                isSyncing = false,
                lastSyncedTime = System.currentTimeMillis(),
                status = "All memory databases successfully secured and synced to cloud storage."
            )
        }
    }
}
