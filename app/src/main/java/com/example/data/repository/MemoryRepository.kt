package com.example.data.repository

import android.graphics.Bitmap
import android.util.Base64
import com.example.data.api.*
import com.example.data.local.MemoryDao
import com.example.data.local.MemoryNote
import com.example.data.local.TodoTask
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MemoryRepository(private val memoryDao: MemoryDao) {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // --- Local Notes Operations ---
    val allNotes: Flow<List<MemoryNote>> = memoryDao.getAllNotesFlow()

    suspend fun getNoteById(id: Int): MemoryNote? = withContext(Dispatchers.IO) {
        memoryDao.getNoteById(id)
    }

    suspend fun saveNote(note: MemoryNote): Long = withContext(Dispatchers.IO) {
        memoryDao.insertNote(note)
    }

    suspend fun deleteNote(note: MemoryNote) = withContext(Dispatchers.IO) {
        memoryDao.deleteNote(note)
    }

    suspend fun deleteNoteById(id: Int) = withContext(Dispatchers.IO) {
        memoryDao.deleteNoteById(id)
    }

    // --- Local Tasks Operations ---
    val allTasks: Flow<List<TodoTask>> = memoryDao.getAllTasksFlow()

    suspend fun getTaskById(id: Int): TodoTask? = withContext(Dispatchers.IO) {
        memoryDao.getTaskById(id)
    }

    suspend fun saveTask(task: TodoTask): Long = withContext(Dispatchers.IO) {
        memoryDao.insertTask(task)
    }

    suspend fun deleteTask(task: TodoTask) = withContext(Dispatchers.IO) {
        memoryDao.deleteTask(task)
    }

    suspend fun deleteTaskById(id: Int) = withContext(Dispatchers.IO) {
        memoryDao.deleteTaskById(id)
    }

    // --- AI Speech & Natural Language Understanding ---
    suspend fun parseNaturalSpeech(speechText: String): Map<String, Any?>? = withContext(Dispatchers.IO) {
        val apiKey = RetrofitClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext null

        val prompt = """
            Analyze the following spoken memory: "$speechText".
            Extract structured details including: Product Name, Price, Store Name, Due Date, Category, Priority, and Description.
            Respond strictly in the following JSON format:
            {
              "title": "A short descriptive title",
              "price": 120.50,
              "storeName": "Name of the store",
              "dueDateString": "YYYY-MM-DD or empty",
              "category": "Shopping or Personal or Work or Study",
              "priority": "LOW or MEDIUM or HIGH",
              "description": "Clean summary of the memory"
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = RetrofitClient.geminiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!jsonText.isNullOrEmpty()) {
                val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                val adapter = moshi.adapter<Map<String, Any?>>(type)
                return@withContext adapter.fromJson(jsonText)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        null
    }

    // --- AI Natural Language Search ---
    suspend fun performAISearch(query: String, notesList: List<MemoryNote>): List<Int> = withContext(Dispatchers.IO) {
        val apiKey = RetrofitClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || notesList.isEmpty()) return@withContext emptyList()

        val notesSummary = notesList.map { note ->
            mapOf(
                "id" to note.id,
                "title" to note.title,
                "description" to note.description,
                "voiceText" to note.voiceText,
                "type" to note.type,
                "category" to note.category,
                "tags" to note.tags,
                "storeName" to note.storeName,
                "homeworkSubject" to note.homeworkSubject
            )
        }
        val notesJson = moshi.adapter(List::class.java).toJson(notesSummary)

        val prompt = """
            You are an intelligent search indexer for a personal memory assistant. Here is a list of the user's notes:
            $notesJson
            
            The user is searching for: "$query".
            Analyze the notes' contents (titles, descriptions, categories, tags, voice texts, subjects, store names, etc.) to understand user intent.
            Select the notes that match the intent of the user's query (e.g., if they ask for "shoes I wanted to buy", find shopping notes about shoes, or if they ask "chemistry homework", find chemistry homework notes).
            
            Respond strictly with a JSON object containing a list of matched note IDs:
            {
              "matchedIds": [1, 3]
            }
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(responseMimeType = "application/json")
        )

        try {
            val response = RetrofitClient.geminiService.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (!jsonText.isNullOrEmpty()) {
                val adapter = moshi.adapter(AISearchResult::class.java)
                val result = adapter.fromJson(jsonText)
                return@withContext result?.matchedIds ?: emptyList()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        emptyList()
    }

    // --- AI OCR (Image to Text) ---
    suspend fun performOCR(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val apiKey = RetrofitClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") return@withContext "API Key missing. Enter key in Secrets."

        val base64Image = bitmap.toBase64()
        val prompt = """
            Extract all readable text, data, item lists, and details from this image.
            Keep it structured, clear, and return the complete extracted text in detail, formatted nicely.
            If it's a receipt, bill, book page, document, or label, extract everything including names, totals, dates, and prices.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(
                Content(
                    parts = listOf(
                        Part(text = prompt),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image))
                    )
                )
            )
        )

        try {
            val response = RetrofitClient.geminiService.generateContent(apiKey, request)
            return@withContext response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "No text detected."
        } catch (e: Exception) {
            return@withContext "OCR Error: ${e.localizedMessage}"
        }
    }

    // --- AI Assistant Chat with Command Actions ---
    suspend fun executeAssistantCommand(
        command: String,
        notesList: List<MemoryNote>,
        tasksList: List<TodoTask>
    ): AssistantResponse = withContext(Dispatchers.IO) {
        val apiKey = RetrofitClient.getApiKey()
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext AssistantResponse("Please configure your GEMINI_API_KEY in the Secrets panel to chat with the AI Assistant.")
        }

        val notesSummary = notesList.map { note ->
            mapOf(
                "id" to note.id,
                "title" to note.title,
                "description" to note.description,
                "voiceText" to note.voiceText,
                "type" to note.type,
                "category" to note.category,
                "isBought" to note.isBought,
                "storeName" to note.storeName,
                "price" to note.price,
                "homeworkSubject" to note.homeworkSubject
            )
        }
        val tasksSummary = tasksList.map { task ->
            mapOf(
                "id" to task.id,
                "title" to task.title,
                "description" to task.description,
                "type" to task.type,
                "isCompleted" to task.isCompleted,
                "priority" to task.priority
            )
        }

        val notesJson = moshi.adapter(List::class.java).toJson(notesSummary)
        val tasksJson = moshi.adapter(List::class.java).toJson(tasksSummary)
        val currentTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())

        val systemPrompt = """
            You are a personal voice and memory AI assistant. Here is the list of the user's current notes:
            $notesJson
            
            And here is the list of the user's current to-do tasks:
            $tasksJson
            
            The user's current local date/time is $currentTime.
            
            The user gave a command or question: "$command".
            
            If the command asks you to list or find notes (e.g., 'show unfinished tasks', 'find notes about shoes'), describe or list the relevant items from the user's database in a helpful way.
            
            If the command asks you to perform an action (e.g., 'create a shopping note for a watch with price 200', 'remind me to study chemistry tomorrow'), respond with what you will do AND append a structured JSON block at the very end of your response inside a markdown code block starting with ```json-action and ending with ```.
            
            Example actions:
            To create a note:
            ```json-action
            {
              "action": "CREATE_NOTE",
              "title": "Smart Watch",
              "description": "Buy a smartwatch from Apple store",
              "type": "SHOPPING",
              "category": "Shopping",
              "price": 200.0,
              "storeName": "Apple Store",
              "priority": "MEDIUM"
            }
            ```
            To create a task:
            ```json-action
            {
              "action": "CREATE_TASK",
              "title": "Study Chemistry",
              "description": "Complete assignment",
              "type": "DAILY",
              "priority": "HIGH"
            }
            ```
            
            If no action is needed, just answer the question based on the user's notes and tasks in a friendly, conversational manner.
        """.trimIndent()

        val request = GeminiRequest(
            contents = listOf(Content(parts = listOf(Part(text = command)))),
            systemInstruction = Content(parts = listOf(Part(text = systemPrompt)))
        )

        try {
            val response = RetrofitClient.geminiService.generateContent(apiKey, request)
            val reply = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: "I couldn't process that command."
            
            // Try to extract any JSON-action block
            var actionBlock: Map<String, Any?>? = null
            if (reply.contains("```json-action")) {
                try {
                    val startIdx = reply.indexOf("```json-action") + 14
                    val endIdx = reply.indexOf("```", startIdx)
                    if (endIdx > startIdx) {
                        val jsonString = reply.substring(startIdx, endIdx).trim()
                        val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
                        actionBlock = moshi.adapter<Map<String, Any?>>(type).fromJson(jsonString)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            return@withContext AssistantResponse(
                reply = reply.replace("```json-action[\\s\\S]*?```".toRegex(), "").trim(),
                action = actionBlock
            )
        } catch (e: Exception) {
            return@withContext AssistantResponse("Error processing assistant command: ${e.localizedMessage}")
        }
    }

    // --- Helper Extensions ---
    private fun Bitmap.toBase64(): String {
        val outputStream = ByteArrayOutputStream()
        this.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}

// --- Auxiliary Classes ---
@JsonClass(generateAdapter = true)
data class AISearchResult(
    @Json(name = "matchedIds") val matchedIds: List<Int>
)

data class AssistantResponse(
    val reply: String,
    val action: Map<String, Any?>? = null
)
