package com.moonlight.moonai.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moonlight.moonai.LlamaCppEngine
import com.moonlight.moonai.data.Message
import com.moonlight.moonai.data.Model
import com.moonlight.moonai.data.repository.ChatRepository
import com.moonlight.moonai.data.repository.ModelRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val llamaEngine: LlamaCppEngine,
    private val chatRepository: ChatRepository,
    private val modelRepository: ModelRepository
) : ViewModel() {

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _currentModel = MutableStateFlow<Model?>(null)
    val currentModel: StateFlow<Model?> = _currentModel.asStateFlow()

    private val _availableModels = MutableStateFlow<List<Model>>(emptyList())
    val availableModels: StateFlow<List<Model>> = _availableModels.asStateFlow()

    private val _isLoadingModel = MutableStateFlow(false)
    val isLoadingModel: StateFlow<Boolean> = _isLoadingModel.asStateFlow()

    private val _tokenUsage = MutableStateFlow(TokenUsage(0, 512))
    val tokenUsage: StateFlow<TokenUsage> = _tokenUsage.asStateFlow()

    private val _chatHistory = MutableStateFlow<List<ChatHistoryItem>>(emptyList())
    val chatHistory: StateFlow<List<ChatHistoryItem>> = _chatHistory.asStateFlow()

    private var currentChatId: String? = null

    init {
        initializeChat()
        loadModels()
        loadChatHistory()
    }

    private fun loadModels() {
        viewModelScope.launch {
            modelRepository.getAllModels().collect { models ->
                _availableModels.value = models
                
                // Load active model if available
                val activeModel = models.find { it.isActive }
                if (activeModel != null && _currentModel.value == null) {
                    loadModel(activeModel)
                }
            }
        }
    }

    private fun initializeChat() {
        viewModelScope.launch {
            try {
                // Create a default chat if none exists
                currentChatId = chatRepository.createChat(
                    title = "New Chat",
                    modelId = null
                )
                
                // ✅ Load messages once (don't keep collecting to avoid overwriting streaming state)
                currentChatId?.let { chatId ->
                    val initialMessages = chatRepository.getMessagesSync(chatId)
                    _messages.value = initialMessages
                }
            } catch (e: Exception) {
                _error.value = "Failed to initialize chat: ${e.message}"
            }
        }
    }

    fun switchModel(model: Model) {
        viewModelScope.launch {
            try {
                _isLoadingModel.value = true
                _error.value = null

                // Unload current model
                if (llamaEngine.isModelLoaded()) {
                    llamaEngine.unloadModel()
                }

                // Load new model
                loadModel(model)

                // Update active model in database
                modelRepository.setActiveModel(model.id)
                
                // ✅ Clear chat history — new model has no context of previous conversation
                _messages.value = emptyList()
                
                // ✅ Reset token usage
                _tokenUsage.value = TokenUsage(0, 512)

            } catch (e: Exception) {
                _error.value = "Failed to switch model: ${e.message}"
            } finally {
                _isLoadingModel.value = false
            }
        }
    }

    private suspend fun loadModel(model: Model) {
        try {
            _isLoadingModel.value = true
            android.util.Log.i("ChatViewModel", "Starting to load model: ${model.name}")
            android.util.Log.i("ChatViewModel", "Model path: ${model.filePath}")
            android.util.Log.i("ChatViewModel", "Model size: ${model.sizeBytes / (1024 * 1024)} MB")
            
            val modelFile = java.io.File(model.filePath)
            if (!modelFile.exists()) {
                throw IllegalArgumentException("Model file not found at: ${model.filePath}")
            }
            
            android.util.Log.i("ChatViewModel", "Model file exists, loading...")
            
            // ✅ Optimized settings for mobile (CPU-only for now)
            val contextSize = 512
            llamaEngine.loadModel(
                modelFile = modelFile,
                contextSize = contextSize,  // ✅ Reduced context for faster inference
                threads = 4,        // ✅ Use performance cores only
                gpuLayers = 0       // ✅ CPU-only (GPU support can be added later)
            )
            
            _currentModel.value = model
            _tokenUsage.value = TokenUsage(0, contextSize)
            android.util.Log.i("ChatViewModel", "Model loaded successfully!")
        } catch (e: Exception) {
            android.util.Log.e("ChatViewModel", "Failed to load model", e)
            _error.value = "Failed to load model: ${e.message}"
        } finally {
            _isLoadingModel.value = false
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank() || _isGenerating.value) return

        val userMessage = Message(content = content.trim(), isUser = true)
        
        // ✅ Add user message to in-memory state immediately
        _messages.update { it + userMessage }
        
        // Save to DB asynchronously (don't wait)
        viewModelScope.launch {
            try {
                currentChatId?.let { chatId ->
                    chatRepository.saveMessage(chatId, userMessage)
                }
            } catch (e: Exception) {
                _error.value = "Failed to save message: ${e.message}"
            }
        }

        // Generate response immediately
        generateResponse(content.trim())
    }

    private fun generateResponse(prompt: String) {
        viewModelScope.launch {
            try {
                _isGenerating.value = true
                _error.value = null
                
                android.util.Log.i("ChatViewModel", "Starting generation for prompt: $prompt")

                if (!llamaEngine.isModelLoaded()) {
                    _error.value = "No model loaded. Please select a model first."
                    _isGenerating.value = false
                    return@launch
                }

                val aiMessageId = java.util.UUID.randomUUID().toString()
                var accumulatedText = ""

                // ✅ Add placeholder message directly to _messages (no DB yet)
                val placeholderMsg = Message(
                    id = aiMessageId,
                    content = "",
                    isUser = false,
                    isStreaming = true
                )
                _messages.update { it + placeholderMsg }

                // ✅ Use automatic chat template from GGUF metadata
                val formattedPrompt = buildPrompt(prompt)
                android.util.Log.i("ChatViewModel", "Formatted prompt: $formattedPrompt")
                
                // Estimate prompt tokens (rough approximation: 1 token ≈ 4 chars)
                val promptTokens = formattedPrompt.length / 4
                _tokenUsage.value = _tokenUsage.value.copy(used = promptTokens)

                android.util.Log.i("ChatViewModel", "Calling generateStream...")
                var tokenCount = 0
                
                llamaEngine.generateStream(
                    prompt = formattedPrompt,
                    maxTokens = 512,
                    temperature = 0.8f
                ).collect { token ->
                    tokenCount++
                    android.util.Log.i("ChatViewModel", "Token #$tokenCount: '$token'")
                    
                    accumulatedText += token
                    android.util.Log.i("ChatViewModel", "Accumulated text so far: '$accumulatedText'")
                    
                    // Update token usage
                    val currentUsage = _tokenUsage.value
                    _tokenUsage.value = currentUsage.copy(used = currentUsage.used + 1)
                    
                    // ✅ C++ layer handles EOS tokens automatically via llama_vocab_is_eog()
                    // No need for manual stop sequence detection here
                    
                    // ✅ Remove partial stop tokens from display text (cosmetic only)
                    val displayText = removePartialStopToken(accumulatedText)
                    android.util.Log.i("ChatViewModel", "Display text (after removing partial): '$displayText'")
                    
                    // ✅ Update _messages directly — guaranteed UI refresh
                    _messages.update { msgs ->
                        msgs.map { msg ->
                            if (msg.id == aiMessageId)
                                msg.copy(content = displayText, isStreaming = true)
                            else msg
                        }
                    }
                }

                android.util.Log.i("ChatViewModel", "Generation complete! Total tokens: $tokenCount")
                android.util.Log.i("ChatViewModel", "Final accumulated text: '$accumulatedText'")

                // ✅ Clean up any leftover stop token artifacts (cosmetic only)
                // C++ already stopped at the right place via llama_vocab_is_eog()
                val finalText = accumulatedText.trim()
                
                android.util.Log.i("ChatViewModel", "Final cleaned text: '$finalText'")
                
                // ✅ Mark streaming done in _messages
                _messages.update { msgs ->
                    msgs.map { msg ->
                        if (msg.id == aiMessageId)
                            msg.copy(content = finalText, isStreaming = false)
                        else msg
                    }
                }
                
                // ✅ Now persist final message to DB (once, not on every token)
                currentChatId?.let { chatId ->
                    android.util.Log.i("ChatViewModel", "Saving final message to DB")
                    val finalMsg = Message(
                        id = aiMessageId,
                        content = finalText,
                        isUser = false,
                        isStreaming = false
                    )
                    chatRepository.saveMessage(chatId, finalMsg)
                }
                
                // Log current messages state
                android.util.Log.i("ChatViewModel", "Current messages in state: ${_messages.value.size}")
                _messages.value.forEachIndexed { index, msg ->
                    android.util.Log.i("ChatViewModel", "  Message $index: isUser=${msg.isUser}, content='${msg.content.take(50)}', isStreaming=${msg.isStreaming}")
                }

            } catch (e: Exception) {
                android.util.Log.e("ChatViewModel", "Error generating response", e)
                _error.value = "Error generating response: ${e.message}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    /**
     * Build conversation prompt using the model's embedded chat template
     * Works automatically with any model (Gemma, Llama, Mistral, etc.)
     */
    private suspend fun buildPrompt(currentPrompt: String): String {
        // ✅ Use in-memory _messages to avoid race conditions
        // ✅ Drop the last message (current user msg just added by sendMessage)
        val history = _messages.value
            .filter { !it.isStreaming && it.content.isNotBlank() }
            .dropLast(1)  // Remove the current user message
            .takeLast(10)
            .map { msg ->
                com.moonlight.moonai.data.ChatMessage(
                    role = if (msg.isUser) "user" else "assistant",
                    content = msg.content
                )
            }
        
        // Add current user message
        val allMessages = history + com.moonlight.moonai.data.ChatMessage(
            role = "user",
            content = currentPrompt
        )
        
        // ✅ Let llama.cpp apply the correct template from GGUF metadata
        return llamaEngine.applyTemplate(allMessages)
    }

    /**
     * Remove partial stop tokens from the end of text to prevent them from showing in UI
     * Handles cases where stop tokens arrive split across multiple token callbacks
     */
    private fun removePartialStopToken(text: String): String {
        // Common stop tokens across different models
        val stopTokens = listOf(
            "<end_of_turn>", "<start_of_turn>",  // Gemma 3
            "<turn|>", "<|turn>",                 // Gemma 4
            "</s>", "<|endoftext|>",              // Generic
            "<|im_end|>", "<|im_start|>"          // ChatML
        )
        
        for (stopToken in stopTokens) {
            // Check all prefixes of the stop token
            for (len in 1 until stopToken.length) {
                val prefix = stopToken.substring(0, len)
                if (text.endsWith(prefix)) {
                    return text.dropLast(prefix.length)
                }
            }
        }
        
        return text
    }

    fun stopGeneration() {
        llamaEngine.stopGeneration()
        _isGenerating.value = false
        
        // ✅ Update in-memory state to mark streaming as complete
        _messages.update { msgs ->
            msgs.map { msg ->
                if (msg.isStreaming)
                    msg.copy(isStreaming = false)
                else msg
            }
        }
        
        // Persist to DB
        viewModelScope.launch {
            val stoppedMessage = _messages.value.find { !it.isUser && it.content.isNotEmpty() }
            if (stoppedMessage != null && currentChatId != null) {
                chatRepository.saveMessage(currentChatId!!, stoppedMessage)
            }
        }
    }

    fun clearError() {
        _error.value = null
    }

    fun startNewChat() {
        viewModelScope.launch {
            try {
                // Create a new chat
                currentChatId = chatRepository.createChat(
                    title = "New Chat",
                    modelId = _currentModel.value?.id
                )
                
                // Clear messages
                _messages.value = emptyList()
                
                // Reset token usage
                _tokenUsage.value = TokenUsage(0, _tokenUsage.value.max)
                
                // Reload chat history
                loadChatHistory()
                
            } catch (e: Exception) {
                _error.value = "Failed to create new chat: ${e.message}"
            }
        }
    }

    fun loadChat(chatId: String) {
        viewModelScope.launch {
            try {
                currentChatId = chatId
                
                // Load messages for this chat
                val messages = chatRepository.getMessagesSync(chatId)
                _messages.value = messages
                
                // Reset token usage
                _tokenUsage.value = TokenUsage(0, _tokenUsage.value.max)
                
            } catch (e: Exception) {
                _error.value = "Failed to load chat: ${e.message}"
            }
        }
    }

    private fun loadChatHistory() {
        viewModelScope.launch {
            chatRepository.getAllChats().collect { chats ->
                // Convert ChatInfo to ChatHistoryItem
                val historyItems = chats
                    .sortedByDescending { it.lastMessageTimestamp }
                    .mapNotNull { chatInfo ->
                        // Get first user message for preview
                        val messages = chatRepository.getMessagesSync(chatInfo.id)
                        val firstUserMessage = messages.firstOrNull { it.isUser }?.content
                        
                        if (firstUserMessage != null) {
                            ChatHistoryItem(
                                id = chatInfo.id,
                                firstMessage = firstUserMessage.take(50) + if (firstUserMessage.length > 50) "..." else ""
                            )
                        } else null
                    }
                
                _chatHistory.value = historyItems
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch {
            llamaEngine.unloadModel()
        }
    }
}




data class TokenUsage(
    val used: Int,
    val max: Int
) {
    val percentage: Float
        get() = if (max > 0) (used.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
}

data class ChatHistoryItem(
    val id: String,
    val firstMessage: String
)
