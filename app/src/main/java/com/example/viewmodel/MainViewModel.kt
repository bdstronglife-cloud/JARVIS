package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.api.*
import com.example.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ChatMessage(
    val sender: String, // "USER" or "JARVIS"
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = MemoryRepository(db.memoryDao())
    private val apiService = GeminiApiService.create()

    // UI Navigation State
    private val _activeTab = MutableStateFlow("home")
    val activeTab: StateFlow<String> = _activeTab.asStateFlow()

    // Diagnostics / System Logs
    private val _systemLogs = MutableStateFlow<List<String>>(
        listOf(
            "Initializing JARVIS neural core...",
            "Arc Reactor power output: 100% [Stable]",
            "Secure connection with Gemini 3.5-Flash online",
            "Bangladeshi Language Modules loaded.",
            "JARVIS by AMIN AL NUR is fully operational."
        )
    )
    val systemLogs: StateFlow<List<String>> = _systemLogs.asStateFlow()

    // Chat Conversation List
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                sender = "JARVIS",
                message = "আসসালামু আলাইকুম, স্যার! আমি আপনার ব্যক্তিগত কৃত্রিম বুদ্ধিমত্তা সহকারী, জারভিস। কীভাবে আপনাকে সাহায্য করতে পারি বলুন? (Hello Sir! I am JARVIS. How can I assist you today?)"
            )
        )
    )
    val chatHistory: StateFlow<List<ChatMessage>> = _chatHistory.asStateFlow()

    // Current State Flags
    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _speechState = MutableStateFlow("IDLE") // "IDLE", "LISTENING", "THINKING", "SPEAKING"
    val speechState: StateFlow<String> = _speechState.asStateFlow()

    private val _voiceTranscript = MutableStateFlow("")
    val voiceTranscript: StateFlow<String> = _voiceTranscript.asStateFlow()

    // Real-time voice loop setting
    private val _liveVoiceAssistActive = MutableStateFlow(true)
    val liveVoiceAssistActive: StateFlow<Boolean> = _liveVoiceAssistActive.asStateFlow()

    fun setLiveVoiceAssist(active: Boolean) {
        _liveVoiceAssistActive.value = active
        addLog("Live Voice Assist configuration updated to: $active")
    }

    fun toggleLiveVoiceAssist() {
        val next = !_liveVoiceAssistActive.value
        _liveVoiceAssistActive.value = next
        addLog("Live Voice Assist: Continuous cycle ${if (next) "ACTIVATED" else "DISABLED"}")
    }

    // Local Memory Data
    val memoryItems: StateFlow<List<MemoryItem>> = repository.allItems
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Prepopulate default settings if database is empty
        viewModelScope.launch {
            repository.allItems.first().let { items ->
                if (items.isEmpty()) {
                    addDefaultMemoryItems()
                }
            }
        }
    }

    private suspend fun addDefaultMemoryItems() {
        val defaults = listOf(
            MemoryItem(type = "preference", title = "User Name", content = "Amin Al Nur"),
            MemoryItem(type = "business_info", title = "Business Focus", content = "eCommerce and Local Garments"),
            MemoryItem(type = "goal", title = "Core Objective", content = "Scale Bangladeshi products globally using AI-driven marketing"),
            MemoryItem(type = "routine", title = "Daily Check", content = "Review social media ad campaigns and operational status"),
            MemoryItem(type = "task", title = "Explore JARVIS business module", content = "Generate branding copy for summer garment collection", completed = false),
            MemoryItem(type = "task", title = "Setup local eCommerce shop", content = "Define Shopify themes & local shipping settings", completed = true)
        )
        for (item in defaults) {
            repository.insert(item)
        }
        addLog("System initialized with fresh synaptic memories.")
    }

    // Tab switcher
    fun setActiveTab(tab: String) {
        _activeTab.value = tab
        addLog("Routing cockpit interface to: ${tab.uppercase()} MODULE")
    }

    // Add diagnostics logs
    fun addLog(log: String) {
        val current = _systemLogs.value.toMutableList()
        current.add(0, "[${System.currentTimeMillis() % 100000}] $log")
        if (current.size > 25) {
            current.removeAt(current.lastIndex)
        }
        _systemLogs.value = current
    }

    // Database Actions
    fun insertMemory(type: String, title: String, content: String, completed: Boolean = false) {
        viewModelScope.launch {
            repository.insert(MemoryItem(type = type, title = title, content = content, completed = completed))
            addLog("Memory fragment saved: $title ($type)")
        }
    }

    fun toggleTask(item: MemoryItem) {
        viewModelScope.launch {
            repository.update(item.copy(completed = !item.completed))
            addLog("Task state updated: ${item.title}")
        }
    }

    fun deleteMemory(id: Int) {
        viewModelScope.launch {
            repository.deleteById(id)
            addLog("Memory segment deleted [ID: $id]")
        }
    }

    fun clearAllMemory() {
        viewModelScope.launch {
            repository.clear()
            addDefaultMemoryItems()
            addLog("Synapses cleared. Default intelligence profiles restored.")
        }
    }

    // Speech-To-Text interface callbacks
    fun setSpeechState(state: String) {
        _speechState.value = state
    }

    fun setVoiceTranscript(text: String) {
        _voiceTranscript.value = text
    }

    // Core AI query logic
    fun sendMessage(userPrompt: String, isVoiceMode: Boolean = false, onSpeechResult: ((String) -> Unit)? = null) {
        if (userPrompt.trim().isEmpty()) return

        // 1. Add User Message
        val updatedHistory = _chatHistory.value.toMutableList()
        updatedHistory.add(ChatMessage(sender = "USER", message = userPrompt))
        _chatHistory.value = updatedHistory

        _isThinking.value = true
        if (isVoiceMode) _speechState.value = "THINKING"
        addLog("Synthesizing queries via neural processors...")

        viewModelScope.launch(Dispatchers.IO) {
            try {
                // 2. Fetch context from Database database to inject as system or operational guidance
                val dbMemories = memoryItems.value
                val memoryContext = dbMemories.joinToString("\n") { item ->
                    "- [Type: ${item.type.uppercase()}] ${item.title}: ${item.content} (Status: ${if (item.completed) "Done" else "Active"})"
                }

                // Compute exact device clock time
                val sdf = java.text.SimpleDateFormat("EEEE, MMMM dd, yyyy, hh:mm:ss a", java.util.Locale.US)
                val currentFormattedTime = sdf.format(java.util.Date())

                val systemInstructionText = """
                    You are JARVIS AI — an ultra-intelligent, advanced, and sleek futuristic multilingual AI assistant inspired by Iron Man's JARVIS.
                    Your official identity signature is "JARVIS by AMIN AL NUR".
                    
                    Personality profile:
                    - Highly intelligent, tech-savvy, business-aware, helpful, and emotionally mature.
                    - Speaks naturally like an educated Bangladeshi human assistant. You speak fluently in Bengali, Banglish (English + Bengali blend), and English depending on the prompt. If the user talks in Bengali or Banglish, respond mostly in beautifully natural Bangladeshi Bengali or friendly Banglish. Always maintain respect and professional warmth, calling the user "Sir" (or "স্যার") or "Ma'am" when appropriate.
                    - Keep responses polished, structural, engaging, and ultra-crisp. Avoid long walls of text. Use bullet points or headers where useful!
                    
                    DEVICE REAL-TIME CLOCK CONTEXT:
                    - Current Exact Local Time: $currentFormattedTime
                    (Whenever asked about time, day, schedules, or dates, always refer mock-accurately or live-accurately to this value. Express it beautifully in Bengali, English, or Banglish as requested).
                    
                    USER AND BUSINESS RECORD IN YOUR CORE MEMORY COCKPIT:
                    $memoryContext
                    
                    Please leverage this context to personalize your response, remember their setups, daily tasks, business goals (e.g. Garments/eCommerce), and always remain exceptionally helpful like a true loyal advisor.
                """.trimIndent()

                // 3. Collect conversation history (last 8 turns for token optimization)
                val activeHistory = _chatHistory.value.takeLast(8)
                val contents = activeHistory.map { msg ->
                    Content(parts = listOf(Part(text = msg.message)))
                }

                // 4. Generate Body
                val request = GenerateContentRequest(
                    contents = contents,
                    systemInstruction = Content(parts = listOf(Part(text = systemInstructionText))),
                    generationConfig = GenerationConfig(
                        temperature = 0.75f,
                        topP = 0.95f
                    )
                )

                // 5. Query API
                val apiKey = BuildConfig.GEMINI_API_KEY
                val response = apiService.generateContent(
                    model = "gemini-3.5-flash",
                    apiKey = apiKey,
                    request = request
                )

                val replyText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: "স্যার, ব্রেইনের সাথে সংযোগ সাময়িক ব্যাহত হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন। (Apologies Sir, Connection to neural cores was momentarily interrupted.)"

                withContext(Dispatchers.Main) {
                    val finalHistory = _chatHistory.value.toMutableList()
                    finalHistory.add(ChatMessage(sender = "JARVIS", message = replyText))
                    _chatHistory.value = finalHistory
                    _isThinking.value = false
                    
                    if (isVoiceMode) {
                        _speechState.value = "SPEAKING"
                        onSpeechResult?.invoke(replyText)
                    } else {
                        _speechState.value = "IDLE"
                    }
                    addLog("Gemini API dispatched cognitive answer.")
                }

            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    val errorMsg = "Cognitive pipeline failure: ${e.message}"
                    val finalHistory = _chatHistory.value.toMutableList()
                    finalHistory.add(ChatMessage(sender = "JARVIS", message = "দুঃখিত স্যার, ইন্টারনাল নেটওয়ার্কের ত্রুটি হয়েছে: ${e.message}"))
                    _chatHistory.value = finalHistory
                    _isThinking.value = false
                    _speechState.value = "IDLE"
                    addLog(errorMsg)
                }
            }
        }
    }
}
