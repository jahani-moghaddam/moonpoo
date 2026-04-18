# Design Document: Offline AI Assistant (Ollandroid)

## Overview

Ollandroid is built as a modern Android application using Jetpack Compose, Kotlin coroutines, and ollama.cpp for on-device LLM inference. The architecture follows clean architecture principles with clear separation between UI, domain logic, and data layers. The app uses ollama.cpp as the inference engine due to its mobile-optimized design, native GGUF support, and built-in function calling capabilities.

### Key Design Decisions

1. **Inference Engine: ollama.cpp**
   - Mobile-optimized with lower memory footprint than llama.cpp
   - Native GGUF format support with excellent quantization
   - Built-in function calling support (compatible with OpenAI function calling format)
   - Active development with Android NDK bindings
   - Hardware acceleration via Vulkan/OpenCL on Android

2. **UI Framework: Jetpack Compose with Material 3**
   - Declarative UI for reactive chat interface
   - Built-in theming support for dark/light modes
   - Smooth animations and transitions
   - Efficient recomposition for streaming text

3. **Dependency Injection: Hilt**
   - Simplified DI setup for Android
   - ViewModel integration
   - Scoped dependencies for model lifecycle

4. **Persistence: Room + DataStore**
   - Room for structured chat history and model metadata
   - DataStore for user preferences and settings
   - Efficient querying and pagination

5. **Concurrency: Kotlin Coroutines + Flow**
   - Structured concurrency for model inference
   - Flow for streaming token generation
   - StateFlow for reactive UI updates

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                         UI Layer                             │
│  (Jetpack Compose Screens + ViewModels)                     │
│                                                              │
│  ChatScreen  ModelLibraryScreen  SettingsScreen             │
│      │              │                  │                     │
│      └──────────────┴──────────────────┘                     │
│                     │                                        │
└─────────────────────┼────────────────────────────────────────┘
                      │
┌─────────────────────┼────────────────────────────────────────┐
│                     │         Domain Layer                    │
│                     ▼                                         │
│  ┌──────────────────────────────────────────────────────┐   │
│  │              Use Cases / Interactors                  │   │
│  │  SendMessageUseCase  ExecuteToolUseCase              │   │
│  │  LoadModelUseCase    ImportModelUseCase              │   │
│  └──────────────────────────────────────────────────────┘   │
│                     │                                         │
└─────────────────────┼─────────────────────────────────────────┘
                      │
┌─────────────────────┼─────────────────────────────────────────┐
│                     │          Data Layer                      │
│                     ▼                                          │
│  ┌─────────────────────────┐  ┌──────────────────────────┐   │
│  │   Repositories          │  │   Data Sources           │   │
│  │  ChatRepository         │  │  Room Database           │   │
│  │  ModelRepository        │  │  DataStore               │   │
│  │  ToolRepository         │  │  File System             │   │
│  └─────────────────────────┘  └──────────────────────────┘   │
│                     │                                          │
└─────────────────────┼──────────────────────────────────────────┘
                      │
┌─────────────────────┼──────────────────────────────────────────┐
│                     │      Native/Platform Layer               │
│                     ▼                                           │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │              OllamaCppEngine (JNI)                       │ │
│  │  - Model loading and inference                           │ │
│  │  - Token streaming via callbacks                         │ │
│  │  - Function calling JSON parsing                         │ │
│  └──────────────────────────────────────────────────────────┘ │
│                     │                                           │
│  ┌──────────────────────────────────────────────────────────┐ │
│  │              Android System APIs                         │ │
│  │  Camera  Phone  SMS  Location  Alarms  Contacts         │ │
│  └──────────────────────────────────────────────────────────┘ │
└───────────────────────────────────────────────────────────────┘
```

### Module Structure

```
app/
├── src/main/
│   ├── java/com/moonlight/agentoid/
│   │   ├── ui/
│   │   │   ├── chat/
│   │   │   │   ├── ChatScreen.kt
│   │   │   │   ├── ChatViewModel.kt
│   │   │   │   ├── components/
│   │   │   │   │   ├── MessageBubble.kt
│   │   │   │   │   ├── MessageInput.kt
│   │   │   │   │   ├── ModelSelector.kt
│   │   │   │   │   └── TypingIndicator.kt
│   │   │   ├── models/
│   │   │   │   ├── ModelLibraryScreen.kt
│   │   │   │   ├── ModelLibraryViewModel.kt
│   │   │   │   ├── ImportModelScreen.kt
│   │   │   │   └── ImportModelViewModel.kt
│   │   │   ├── settings/
│   │   │   │   ├── SettingsScreen.kt
│   │   │   │   └── SettingsViewModel.kt
│   │   │   ├── history/
│   │   │   │   ├── ChatHistorySheet.kt
│   │   │   │   └── ChatHistoryViewModel.kt
│   │   │   └── theme/
│   │   │       ├── Color.kt
│   │   │       ├── Theme.kt
│   │   │       └── Type.kt
│   │   ├── domain/
│   │   │   ├── model/
│   │   │   │   ├── Message.kt
│   │   │   │   ├── Chat.kt
│   │   │   │   ├── Model.kt
│   │   │   │   ├── Tool.kt
│   │   │   │   └── ToolCall.kt
│   │   │   ├── usecase/
│   │   │   │   ├── SendMessageUseCase.kt
│   │   │   │   ├── LoadModelUseCase.kt
│   │   │   │   ├── ImportModelUseCase.kt
│   │   │   │   ├── ExecuteToolUseCase.kt
│   │   │   │   └── GetChatHistoryUseCase.kt
│   │   │   └── repository/
│   │   │       ├── ChatRepository.kt
│   │   │       ├── ModelRepository.kt
│   │   │       └── ToolRepository.kt
│   │   ├── data/
│   │   │   ├── local/
│   │   │   │   ├── database/
│   │   │   │   │   ├── AppDatabase.kt
│   │   │   │   │   ├── dao/
│   │   │   │   │   │   ├── ChatDao.kt
│   │   │   │   │   │   ├── MessageDao.kt
│   │   │   │   │   │   └── ModelDao.kt
│   │   │   │   │   └── entity/
│   │   │   │   │       ├── ChatEntity.kt
│   │   │   │   │       ├── MessageEntity.kt
│   │   │   │   │       └── ModelEntity.kt
│   │   │   │   ├── datastore/
│   │   │   │   │   └── PreferencesDataStore.kt
│   │   │   │   └── file/
│   │   │   │       └── ModelFileManager.kt
│   │   │   ├── repository/
│   │   │   │   ├── ChatRepositoryImpl.kt
│   │   │   │   ├── ModelRepositoryImpl.kt
│   │   │   │   └── ToolRepositoryImpl.kt
│   │   │   └── remote/
│   │   │       └── HuggingFaceDownloader.kt
│   │   ├── inference/
│   │   │   ├── OllamaCppEngine.kt
│   │   │   ├── ModelLoader.kt
│   │   │   ├── TokenStreamCallback.kt
│   │   │   └── FunctionCallingParser.kt
│   │   ├── tools/
│   │   │   ├── ToolExecutor.kt
│   │   │   ├── ToolRegistry.kt
│   │   │   ├── impl/
│   │   │   │   ├── CameraTool.kt
│   │   │   │   ├── PhoneTool.kt
│   │   │   │   ├── SmsTool.kt
│   │   │   │   ├── LocationTool.kt
│   │   │   │   ├── AlarmTool.kt
│   │   │   │   ├── AppLauncherTool.kt
│   │   │   │   ├── NotificationTool.kt
│   │   │   │   └── ContactsTool.kt
│   │   │   └── PermissionManager.kt
│   │   ├── di/
│   │   │   ├── AppModule.kt
│   │   │   ├── DatabaseModule.kt
│   │   │   ├── InferenceModule.kt
│   │   │   └── ToolModule.kt
│   │   └── MainActivity.kt
│   ├── cpp/
│   │   ├── ollama_jni.cpp
│   │   ├── ollama_jni.h
│   │   └── CMakeLists.txt
│   └── AndroidManifest.xml
└── build.gradle.kts
```

## Components and Interfaces

### 1. UI Layer Components

#### ChatScreen
Primary conversational interface displaying messages and handling user input.

**State:**
```kotlin
data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val currentModel: Model? = null,
    val isGenerating: Boolean = false,
    val inputText: String = "",
    val error: String? = null
)
```

**Key Functions:**
- Display message list with lazy column
- Handle user input and send button
- Show typing indicator during generation
- Render markdown in messages
- Display model selector in top bar

#### ModelLibraryScreen
Displays installed models with management options.

**State:**
```kotlin
data class ModelLibraryUiState(
    val models: List<Model> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)
```

#### ImportModelScreen
Handles model import from various sources.

**State:**
```kotlin
data class ImportUiState(
    val importMethod: ImportMethod = ImportMethod.LOCAL_FILE,
    val downloadProgress: Float = 0f,
    val isImporting: Boolean = false,
    val error: String? = null
)

enum class ImportMethod {
    LOCAL_FILE,
    HUGGING_FACE,
    SCAN_DOWNLOADS
}
```

### 2. Domain Layer

#### Core Domain Models

```kotlin
data class Message(
    val id: String = UUID.randomUUID().toString(),
    val chatId: String,
    val content: String,
    val role: MessageRole,
    val timestamp: Long = System.currentTimeMillis(),
    val toolCalls: List<ToolCall>? = null,
    val toolResults: List<ToolResult>? = null
)

enum class MessageRole {
    USER, ASSISTANT, SYSTEM, TOOL
}

data class Chat(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val modelId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class Model(
    val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val quantization: String,
    val description: String,
    val isLoaded: Boolean = false
)

data class ToolCall(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val arguments: Map<String, Any>
)

data class ToolResult(
    val toolCallId: String,
    val result: String,
    val isError: Boolean = false
)

data class Tool(
    val name: String,
    val description: String,
    val parameters: ToolParameters,
    val requiredPermissions: List<String>
)

data class ToolParameters(
    val type: String = "object",
    val properties: Map<String, ParameterProperty>,
    val required: List<String>
)

data class ParameterProperty(
    val type: String,
    val description: String,
    val enum: List<String>? = null
)
```

#### Use Cases

**SendMessageUseCase**
```kotlin
class SendMessageUseCase @Inject constructor(
    private val chatRepository: ChatRepository,
    private val ollamaCppEngine: OllamaCppEngine,
    private val toolExecutor: ToolExecutor
) {
    operator fun invoke(
        chatId: String,
        content: String
    ): Flow<MessageStreamEvent> = flow {
        // Save user message
        val userMessage = Message(
            chatId = chatId,
            content = content,
            role = MessageRole.USER
        )
        chatRepository.insertMessage(userMessage)
        
        // Generate assistant response with streaming
        val assistantMessage = Message(
            chatId = chatId,
            content = "",
            role = MessageRole.ASSISTANT
        )
        var accumulatedContent = ""
        var toolCalls: List<ToolCall>? = null
        
        ollamaCppEngine.generateStream(content).collect { event ->
            when (event) {
                is TokenEvent -> {
                    accumulatedContent += event.token
                    emit(MessageStreamEvent.Token(event.token))
                }
                is FunctionCallEvent -> {
                    toolCalls = event.toolCalls
                    emit(MessageStreamEvent.ToolCallDetected(event.toolCalls))
                }
                is CompletionEvent -> {
                    // Save assistant message
                    val finalMessage = assistantMessage.copy(
                        content = accumulatedContent,
                        toolCalls = toolCalls
                    )
                    chatRepository.insertMessage(finalMessage)
                    
                    // Execute tool calls if present
                    toolCalls?.let { calls ->
                        val results = toolExecutor.executeTools(calls)
                        emit(MessageStreamEvent.ToolResults(results))
                        
                        // Continue conversation with tool results
                        // (recursive call with tool results as context)
                    }
                    
                    emit(MessageStreamEvent.Complete)
                }
            }
        }
    }
}

sealed class MessageStreamEvent {
    data class Token(val token: String) : MessageStreamEvent()
    data class ToolCallDetected(val toolCalls: List<ToolCall>) : MessageStreamEvent()
    data class ToolResults(val results: List<ToolResult>) : MessageStreamEvent()
    object Complete : MessageStreamEvent()
}
```

**LoadModelUseCase**
```kotlin
class LoadModelUseCase @Inject constructor(
    private val modelRepository: ModelRepository,
    private val ollamaCppEngine: OllamaCppEngine
) {
    suspend operator fun invoke(modelId: String): Result<Unit> {
        return try {
            val model = modelRepository.getModelById(modelId)
            ollamaCppEngine.loadModel(model.filePath)
            modelRepository.updateModelLoadedState(modelId, true)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
```

**ExecuteToolUseCase**
```kotlin
class ExecuteToolUseCase @Inject constructor(
    private val toolExecutor: ToolExecutor,
    private val permissionManager: PermissionManager
) {
    suspend operator fun invoke(
        toolCall: ToolCall,
        onPermissionRequired: (String, String) -> Boolean
    ): ToolResult {
        val tool = toolExecutor.getTool(toolCall.name)
            ?: return ToolResult(
                toolCallId = toolCall.id,
                result = "Tool not found: ${toolCall.name}",
                isError = true
            )
        
        // Check permissions
        val missingPermissions = tool.requiredPermissions.filter {
            !permissionManager.hasPermission(it)
        }
        
        if (missingPermissions.isNotEmpty()) {
            val granted = onPermissionRequired(
                tool.name,
                missingPermissions.first()
            )
            if (!granted) {
                return ToolResult(
                    toolCallId = toolCall.id,
                    result = "Permission denied for ${tool.name}",
                    isError = true
                )
            }
        }
        
        // Execute tool
        return toolExecutor.execute(toolCall)
    }
}
```

### 3. Data Layer

#### Repositories

**ChatRepository Interface**
```kotlin
interface ChatRepository {
    suspend fun insertChat(chat: Chat)
    suspend fun insertMessage(message: Message)
    suspend fun getChatById(chatId: String): Chat?
    suspend fun getMessagesByChatId(chatId: String): List<Message>
    fun observeMessagesByChatId(chatId: String): Flow<List<Message>>
    suspend fun getAllChats(): List<Chat>
    suspend fun deleteChat(chatId: String)
    suspend fun updateChat(chat: Chat)
}
```

**ModelRepository Interface**
```kotlin
interface ModelRepository {
    suspend fun insertModel(model: Model)
    suspend fun getModelById(modelId: String): Model
    suspend fun getAllModels(): List<Model>
    suspend fun deleteModel(modelId: String)
    suspend fun updateModelLoadedState(modelId: String, isLoaded: Boolean)
    fun observeModels(): Flow<List<Model>>
}
```

#### Database Entities

```kotlin
@Entity(tableName = "chats")
data class ChatEntity(
    @PrimaryKey val id: String,
    val title: String,
    val modelId: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val chatId: String,
    val content: String,
    val role: String,
    val timestamp: Long,
    val toolCallsJson: String? = null,
    val toolResultsJson: String? = null
)

@Entity(tableName = "models")
data class ModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val filePath: String,
    val sizeBytes: Long,
    val quantization: String,
    val description: String,
    val isLoaded: Boolean
)
```

### 4. Inference Layer

#### OllamaCppEngine

```kotlin
class OllamaCppEngine @Inject constructor(
    private val context: Context
) {
    private external fun nativeLoadModel(modelPath: String): Long
    private external fun nativeGenerate(
        modelHandle: Long,
        prompt: String,
        temperature: Float,
        maxTokens: Int
    ): String
    private external fun nativeGenerateStream(
        modelHandle: Long,
        prompt: String,
        temperature: Float,
        maxTokens: Int,
        callback: TokenCallback
    )
    private external fun nativeUnloadModel(modelHandle: Long)
    private external fun nativeGetFunctionCalls(response: String): String
    
    private var modelHandle: Long = 0
    
    companion object {
        init {
            System.loadLibrary("ollama_jni")
        }
    }
    
    suspend fun loadModel(modelPath: String) = withContext(Dispatchers.IO) {
        if (modelHandle != 0L) {
            nativeUnloadModel(modelHandle)
        }
        modelHandle = nativeLoadModel(modelPath)
        if (modelHandle == 0L) {
            throw IllegalStateException("Failed to load model")
        }
    }
    
    fun generateStream(
        prompt: String,
        temperature: Float = 0.7f,
        maxTokens: Int = 2048
    ): Flow<InferenceEvent> = callbackFlow {
        val callback = object : TokenCallback {
            override fun onToken(token: String) {
                trySend(InferenceEvent.TokenEvent(token))
            }
            
            override fun onComplete(fullResponse: String) {
                // Check for function calls
                val functionCallsJson = nativeGetFunctionCalls(fullResponse)
                if (functionCallsJson.isNotEmpty()) {
                    val toolCalls = parseFunctionCalls(functionCallsJson)
                    trySend(InferenceEvent.FunctionCallEvent(toolCalls))
                }
                trySend(InferenceEvent.CompletionEvent)
                close()
            }
            
            override fun onError(error: String) {
                close(Exception(error))
            }
        }
        
        withContext(Dispatchers.IO) {
            nativeGenerateStream(modelHandle, prompt, temperature, maxTokens, callback)
        }
        
        awaitClose { }
    }
    
    private fun parseFunctionCalls(json: String): List<ToolCall> {
        // Parse OpenAI-compatible function calling JSON
        val jsonArray = JSONArray(json)
        return (0 until jsonArray.length()).map { i ->
            val obj = jsonArray.getJSONObject(i)
            ToolCall(
                id = obj.optString("id", UUID.randomUUID().toString()),
                name = obj.getString("name"),
                arguments = parseArguments(obj.getJSONObject("arguments"))
            )
        }
    }
    
    private fun parseArguments(json: JSONObject): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        json.keys().forEach { key ->
            map[key] = json.get(key)
        }
        return map
    }
}

sealed class InferenceEvent {
    data class TokenEvent(val token: String) : InferenceEvent()
    data class FunctionCallEvent(val toolCalls: List<ToolCall>) : InferenceEvent()
    object CompletionEvent : InferenceEvent()
}

interface TokenCallback {
    fun onToken(token: String)
    fun onComplete(fullResponse: String)
    fun onError(error: String)
}
```

### 5. Tool Execution Layer

#### ToolExecutor

```kotlin
class ToolExecutor @Inject constructor(
    private val toolRegistry: ToolRegistry,
    private val context: Context
) {
    suspend fun executeTools(toolCalls: List<ToolCall>): List<ToolResult> {
        return toolCalls.map { toolCall ->
            execute(toolCall)
        }
    }
    
    suspend fun execute(toolCall: ToolCall): ToolResult = withContext(Dispatchers.IO) {
        try {
            val tool = toolRegistry.getTool(toolCall.name)
                ?: return@withContext ToolResult(
                    toolCallId = toolCall.id,
                    result = "Unknown tool: ${toolCall.name}",
                    isError = true
                )
            
            val result = tool.execute(toolCall.arguments)
            ToolResult(
                toolCallId = toolCall.id,
                result = result,
                isError = false
            )
        } catch (e: Exception) {
            ToolResult(
                toolCallId = toolCall.id,
                result = "Error: ${e.message}",
                isError = true
            )
        }
    }
    
    fun getTool(name: String): Tool? = toolRegistry.getTool(name)
}
```

#### Tool Implementations

**CameraTool**
```kotlin
class CameraTool @Inject constructor(
    private val context: Context
) : AndroidTool {
    override val definition = Tool(
        name = "take_photo",
        description = "Captures a photo using the device camera",
        parameters = ToolParameters(
            properties = mapOf(
                "save_to_gallery" to ParameterProperty(
                    type = "boolean",
                    description = "Whether to save the photo to gallery"
                )
            ),
            required = listOf()
        ),
        requiredPermissions = listOf(Manifest.permission.CAMERA)
    )
    
    override suspend fun execute(arguments: Map<String, Any>): String {
        val saveToGallery = arguments["save_to_gallery"] as? Boolean ?: false
        
        // Use CameraX to capture photo
        val photoFile = File(context.cacheDir, "photo_${System.currentTimeMillis()}.jpg")
        
        // Capture logic here (simplified)
        // In real implementation, use CameraX with suspendCoroutine
        
        return if (photoFile.exists()) {
            "Photo captured successfully: ${photoFile.absolutePath}"
        } else {
            throw Exception("Failed to capture photo")
        }
    }
}
```

**PhoneTool**
```kotlin
class PhoneTool @Inject constructor(
    private val context: Context
) : AndroidTool {
    override val definition = Tool(
        name = "call_contact",
        description = "Initiates a phone call to a contact or number",
        parameters = ToolParameters(
            properties = mapOf(
                "number" to ParameterProperty(
                    type = "string",
                    description = "Phone number to call"
                )
            ),
            required = listOf("number")
        ),
        requiredPermissions = listOf(Manifest.permission.CALL_PHONE)
    )
    
    override suspend fun execute(arguments: Map<String, Any>): String {
        val number = arguments["number"] as? String
            ?: throw IllegalArgumentException("Missing 'number' parameter")
        
        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$number")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        
        context.startActivity(intent)
        return "Calling $number"
    }
}
```

**SmsTool**
```kotlin
class SmsTool @Inject constructor(
    private val context: Context
) : AndroidTool {
    override val definition = Tool(
        name = "send_sms",
        description = "Sends an SMS message to a phone number",
        parameters = ToolParameters(
            properties = mapOf(
                "number" to ParameterProperty(
                    type = "string",
                    description = "Phone number to send SMS to"
                ),
                "message" to ParameterProperty(
                    type = "string",
                    description = "Message content"
                )
            ),
            required = listOf("number", "message")
        ),
        requiredPermissions = listOf(Manifest.permission.SEND_SMS)
    )
    
    override suspend fun execute(arguments: Map<String, Any>): String {
        val number = arguments["number"] as? String
            ?: throw IllegalArgumentException("Missing 'number' parameter")
        val message = arguments["message"] as? String
            ?: throw IllegalArgumentException("Missing 'message' parameter")
        
        val smsManager = context.getSystemService(SmsManager::class.java)
        smsManager.sendTextMessage(number, null, message, null, null)
        
        return "SMS sent to $number"
    }
}
```

**LocationTool**
```kotlin
class LocationTool @Inject constructor(
    private val context: Context
) : AndroidTool {
    override val definition = Tool(
        name = "get_location",
        description = "Gets the device's current GPS location",
        parameters = ToolParameters(
            properties = emptyMap(),
            required = emptyList()
        ),
        requiredPermissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    )
    
    override suspend fun execute(arguments: Map<String, Any>): String = suspendCoroutine { continuation ->
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        
        val locationListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                continuation.resume(
                    "Latitude: ${location.latitude}, Longitude: ${location.longitude}"
                )
                locationManager.removeUpdates(this)
            }
            
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        
        locationManager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            0L,
            0f,
            locationListener
        )
        
        // Timeout after 10 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            locationManager.removeUpdates(locationListener)
            if (continuation.context.isActive) {
                continuation.resumeWithException(Exception("Location timeout"))
            }
        }, 10000)
    }
}
```

## Data Models

### Message Flow

```
User Input → UserMessage (saved to DB)
    ↓
OllamaCppEngine.generateStream()
    ↓
Token Stream → UI Update (real-time)
    ↓
Function Call Detected → ToolCall parsed
    ↓
ToolExecutor.execute() → Permission Check → Tool Execution
    ↓
ToolResult → Appended to conversation context
    ↓
Continue generation with tool results
    ↓
Final AssistantMessage (saved to DB)
```

### Model Loading Flow

```
User selects model from library
    ↓
LoadModelUseCase invoked
    ↓
Check available memory
    ↓
OllamaCppEngine.loadModel(modelPath)
    ↓
Native JNI call to ollama.cpp
    ↓
Model loaded into memory
    ↓
Update model state in DB
    ↓
UI reflects loaded model
```

### Tool Execution Flow

```
Model generates function call JSON
    ↓
FunctionCallingParser extracts ToolCall
    ↓
ToolExecutor receives ToolCall
    ↓
Check required permissions
    ↓
If missing → Show Permission Dialog
    ↓
User grants/denies permission
    ↓
If granted → Execute tool via Android APIs
    ↓
Return ToolResult to model
    ↓
Model continues with result context
```

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system—essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: GGUF File Validation
*For any* file provided for import, if the file has a valid GGUF header and structure, the System should accept it and copy it to the Model_Library; otherwise, the System should reject it with a descriptive error.
**Validates: Requirements 1.2, 1.8**

### Property 2: Model Display Completeness
*For any* model in the Model_Library, when displayed in the UI, the rendered output should contain the model's name, size, quantization level, and description.
**Validates: Requirements 1.5**

### Property 3: Model Deletion Cleanup
*For any* model in the Model_Library, after deletion, the model should no longer appear in the library and its file should no longer exist on the filesystem.
**Validates: Requirements 1.6**

### Property 4: Download Progress Reporting
*For any* Hugging Face download in progress, the System should emit progress updates with percentage values between 0 and 100.
**Validates: Requirements 1.3**

### Property 5: Download Integrity Verification
*For any* completed model download, the System should verify file integrity before adding it to the Model_Library.
**Validates: Requirements 1.4**

### Property 6: User Message Alignment
*For any* message sent by the user, it should be displayed right-aligned in the Chat_Interface.
**Validates: Requirements 2.2**

### Property 7: AI Message Streaming
*For any* response generated by the model, it should be displayed left-aligned with tokens appearing incrementally as they are generated.
**Validates: Requirements 2.3**

### Property 8: Typing Indicator Lifecycle
*For any* model generation session, the typing indicator should be visible while generation is in progress and hidden once generation completes or is stopped.
**Validates: Requirements 2.4**

### Property 9: Markdown Rendering
*For any* message containing markdown syntax (code blocks, lists, emphasis), the rendered output should display the formatted content correctly.
**Validates: Requirements 2.5**

### Property 10: Message Context Menu
*For any* message in the chat, long-pressing it should display options to copy, edit, or regenerate.
**Validates: Requirements 2.6**

### Property 11: Model Switching
*For any* two models in the Model_Library, switching from one to the other should unload the first model, load the second model, and update the top bar to display the new model's name.
**Validates: Requirements 2.8**

### Property 12: Theme Adaptation
*For any* theme change (dark to light or light to dark), all UI components in the Chat_Interface should update their colors to match the new theme.
**Validates: Requirements 2.9**

### Property 13: Generation Cancellation
*For any* ongoing model generation, the user should be able to stop it early, and the System should halt token generation immediately.
**Validates: Requirements 2.10**

### Property 14: Offline Inference
*For any* message sent to the model, the Inference_Engine should process it without making network requests.
**Validates: Requirements 3.1**

### Property 15: Hardware Acceleration Utilization
*For any* model loading operation, the System should detect available hardware acceleration (NPU, GPU) and utilize it if present.
**Validates: Requirements 3.2, 3.9**

### Property 16: Token Streaming
*For any* inference operation, tokens should be streamed to the Chat_Interface in real-time as they are generated, not batched.
**Validates: Requirements 3.4**

### Property 17: Inference Error Handling
*For any* error encountered during inference, the System should log the error details and display a user-friendly error message.
**Validates: Requirements 3.6, 9.1, 9.2**

### Property 18: Model Memory Persistence
*For any* loaded model, it should remain in memory across multiple inference operations until the user explicitly switches models or closes the app.
**Validates: Requirements 3.7**

### Property 19: Quantization Format Support
*For any* GGUF model with common quantization levels (Q4_K_M, Q5_K_M, Q8_0), the Inference_Engine should successfully load and run inference.
**Validates: Requirements 3.8**

### Property 20: Tool Call Parsing
*For any* valid function calling JSON generated by the model, the System should correctly parse it and extract the tool name and arguments.
**Validates: Requirements 4.1**

### Property 21: Permission Request Before Tool Execution
*For any* tool that requires a permission not yet granted, the System should display a Permission_Dialog before executing the tool.
**Validates: Requirements 4.2, 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7**

### Property 22: Tool Execution on Approval
*For any* tool call approved by the user, the System should execute the tool and return the results to the model for continued conversation.
**Validates: Requirements 4.3**

### Property 23: Tool Denial Handling
*For any* tool call denied by the user, the System should inform the model that permission was denied without executing the tool.
**Validates: Requirements 4.4**

### Property 24: Tool Execution Error Handling
*For any* tool execution that fails, the System should return an error message to both the user and the model with failure details.
**Validates: Requirements 4.13, 9.4**

### Property 25: Message Persistence Round-Trip
*For any* message sent or received in a chat, it should be immediately persisted to Chat_History, and when the chat is loaded later, the message should be present with identical content.
**Validates: Requirements 5.1, 5.4**

### Property 26: Chat History Sorting
*For any* set of conversations in Chat_History, when displayed in the sidebar, they should be sorted by most recent first (descending by updatedAt timestamp).
**Validates: Requirements 5.3**

### Property 27: Conversation Deletion
*For any* conversation in Chat_History, after deletion, it should no longer appear in the history list and all its messages should be removed from the database.
**Validates: Requirements 5.6**

### Property 28: Chat Export Completeness
*For any* conversation exported to a file, the exported file should contain all messages from that conversation with their content, role, and timestamp.
**Validates: Requirements 5.7**

### Property 29: New Chat Creation
*For any* new chat created by the user, it should start with an empty message list and be saved as a new session in Chat_History.
**Validates: Requirements 5.5**

### Property 30: Graceful Permission Denial
*For any* permission denied by the user, the System should continue functioning normally with the associated tool disabled.
**Validates: Requirements 6.9**

### Property 31: Background Memory Release
*For any* transition to background state, the System should release model memory to conserve resources.
**Validates: Requirements 7.3**

### Property 32: GPU Fallback
*For any* inference operation where GPU delegation is unavailable or fails, the System should fall back to CPU inference without crashing.
**Validates: Requirements 7.5**

### Property 33: System Prompt Application
*For any* conversation with a system prompt configured, the prompt should be prepended to all messages sent to the model in that conversation.
**Validates: Requirements 8.2**

### Property 34: Temperature Parameter Application
*For any* temperature value set by the user, subsequent model generations should use that temperature value.
**Validates: Requirements 8.3**

### Property 35: Max Tokens Limiting
*For any* max tokens value set by the user, model responses should not exceed that token limit.
**Validates: Requirements 8.4**

### Property 36: Data Clearing Selectivity
*For any* app data clearing operation, all Chat_History and settings should be deleted, but Model_Library files should remain intact.
**Validates: Requirements 8.6**

### Property 37: Download Retry Capability
*For any* failed download, the System should provide options to retry or cancel, and retrying should restart the download.
**Validates: Requirements 9.3**

### Property 38: Accessibility Content Descriptions
*For any* interactive UI element, it should have a content description available for screen readers when TalkBack is enabled.
**Validates: Requirements 10.1**

### Property 39: Font Scaling
*For any* system font size setting, text in the Chat_Interface should scale proportionally to match the user's preference.
**Validates: Requirements 10.2**

### Property 40: Keyboard Navigation Support
*For any* UI element in the app, it should be reachable and operable via keyboard or switch access navigation.
**Validates: Requirements 10.3**

### Property 41: Color Contrast Compliance
*For any* text displayed in the UI, the contrast ratio between text and background should meet WCAG AA standards (minimum 4.5:1 for normal text).
**Validates: Requirements 10.4**

### Property 42: Screen Reader Announcements
*For any* new message generated by the model, the System should announce it to screen readers for users with TalkBack enabled.
**Validates: Requirements 10.5**



## Error Handling

### Error Categories

1. **Model Loading Errors**
   - Insufficient memory: Display required vs available memory, suggest smaller model
   - Corrupted model file: Display file validation error, offer to re-download
   - Unsupported format: Display format error with supported formats list
   - File not found: Display file path error, offer to re-import

2. **Inference Errors**
   - Out of memory during generation: Unload model gracefully, suggest restart
   - Hardware acceleration failure: Fall back to CPU, log warning
   - Generation timeout: Stop generation, display timeout message
   - Invalid input: Display input validation error

3. **Tool Execution Errors**
   - Permission denied: Inform model, display permission rationale
   - Tool not found: Return error to model with available tools list
   - Invalid arguments: Return argument validation error to model
   - System API failure: Return system error details to model

4. **Network Errors** (for downloads only)
   - Connection timeout: Pause download, offer retry
   - Download interrupted: Resume from last checkpoint
   - Invalid URL: Display URL validation error
   - Server error: Display server response, offer retry

5. **Storage Errors**
   - Insufficient space: Display required vs available space
   - Write permission denied: Request storage permission
   - Database corruption: Attempt recovery, offer data export

### Error Recovery Strategies

**Graceful Degradation:**
- If GPU fails, fall back to CPU
- If tool permission denied, continue without that tool
- If model loading fails, keep previous model loaded

**User Feedback:**
- All errors display user-friendly messages
- Technical details available in logs
- Actionable suggestions provided (retry, use smaller model, etc.)

**State Consistency:**
- Failed operations don't leave partial state
- Database transactions ensure atomicity
- Model loading is all-or-nothing

## Testing Strategy

### Dual Testing Approach

The testing strategy employs both unit tests and property-based tests to ensure comprehensive coverage:

- **Unit tests**: Verify specific examples, edge cases, and error conditions
- **Property tests**: Verify universal properties across all inputs
- Both approaches are complementary and necessary for complete validation

### Property-Based Testing Configuration

**Framework:** Kotest Property Testing (for Kotlin/Android)

**Configuration:**
- Minimum 100 iterations per property test
- Each property test references its design document property
- Tag format: `Feature: offline-ai-assistant, Property {number}: {property_text}`

**Example Property Test Structure:**
```kotlin
class MessagePersistencePropertyTest {
    @Test
    fun `Property 25 - Message Persistence Round-Trip`() = runTest {
        // Feature: offline-ai-assistant, Property 25: Message Persistence Round-Trip
        checkAll(100, Arb.message()) { message ->
            // Save message
            chatRepository.insertMessage(message)
            
            // Load chat
            val loadedMessages = chatRepository.getMessagesByChatId(message.chatId)
            
            // Verify message present with identical content
            loadedMessages.shouldContain(message)
            val loadedMessage = loadedMessages.first { it.id == message.id }
            loadedMessage.content shouldBe message.content
            loadedMessage.role shouldBe message.role
        }
    }
}
```

### Unit Testing Strategy

**Focus Areas:**
- Specific tool execution examples (camera, phone, SMS, etc.)
- Edge cases (empty input, null values, boundary conditions)
- Error conditions (OOM, permission denied, network failure)
- UI state transitions (loading, error, success)
- Integration points between layers

**Example Unit Test:**
```kotlin
class CameraToolTest {
    @Test
    fun `take_photo tool captures photo and returns file path`() = runTest {
        // Requirement 4.5
        val tool = CameraTool(context)
        val arguments = mapOf("save_to_gallery" to false)
        
        val result = tool.execute(arguments)
        
        result.shouldContain("Photo captured successfully")
        result.shouldContain(".jpg")
    }
    
    @Test
    fun `take_photo tool handles camera unavailable error`() = runTest {
        // Edge case: camera not available
        val tool = CameraTool(contextWithoutCamera)
        val arguments = mapOf("save_to_gallery" to false)
        
        shouldThrow<Exception> {
            tool.execute(arguments)
        }.message.shouldContain("Camera not available")
    }
}
```

### Test Coverage Goals

**Property Tests:**
- All 42 correctness properties implemented as property tests
- Each property test runs minimum 100 iterations
- Smart generators for domain models (Message, Model, ToolCall, etc.)

**Unit Tests:**
- All 8 tool implementations (camera, phone, SMS, location, alarm, app launcher, notification, contacts)
- All error conditions from Error Handling section
- UI component rendering and interactions
- Database operations (CRUD for chats, messages, models)

**Integration Tests:**
- End-to-end message flow (user input → inference → tool call → result → display)
- Model loading and switching
- Permission request and grant flow
- Chat history persistence and loading

### Test Data Generators

**Kotest Arbitrary Generators:**
```kotlin
fun Arb.Companion.message() = arbitrary {
    Message(
        id = Arb.uuid().bind().toString(),
        chatId = Arb.uuid().bind().toString(),
        content = Arb.string(10..500).bind(),
        role = Arb.enum<MessageRole>().bind(),
        timestamp = Arb.long(0..System.currentTimeMillis()).bind()
    )
}

fun Arb.Companion.model() = arbitrary {
    Model(
        id = Arb.uuid().bind().toString(),
        name = Arb.string(5..50).bind(),
        filePath = "/models/${Arb.string(10..20).bind()}.gguf",
        sizeBytes = Arb.long(100_000_000..10_000_000_000).bind(),
        quantization = Arb.of("Q4_K_M", "Q5_K_M", "Q8_0").bind(),
        description = Arb.string(20..200).bind()
    )
}

fun Arb.Companion.toolCall() = arbitrary {
    ToolCall(
        id = Arb.uuid().bind().toString(),
        name = Arb.of(
            "take_photo", "call_contact", "send_sms",
            "get_location", "set_alarm", "open_app"
        ).bind(),
        arguments = Arb.map(
            Arb.string(3..20),
            Arb.string(1..100),
            0..3
        ).bind()
    )
}
```

### Continuous Integration

**Test Execution:**
- All tests run on every commit
- Property tests run with 100 iterations in CI
- Unit tests run with code coverage reporting (target: 80%+)
- Integration tests run on emulator (API 34)

**Performance Benchmarks:**
- Model loading time (target: <10s for 4GB models)
- Token generation rate (target: >2 tokens/sec)
- UI frame rate during streaming (target: 60fps)

## Implementation Phases

### Simplified Production-Ready Approach

This implementation focuses on getting a working, production-ready app with minimal complexity:

**Core Principles:**
1. Use proven, stable libraries (no experimental dependencies)
2. Start with llama.cpp Android bindings (more mature than ollama.cpp)
3. Include pre-configured model download from Hugging Face
4. Focus on essential features first, polish later
5. Everything should work after `./gradlew build`

### Phase 1: Working Chat with Local Inference
- Basic chat UI that actually works
- llama.cpp integration with JNI (include prebuilt binaries)
- One pre-tested model (Phi-3-mini 4-bit GGUF)
- Message persistence with Room
- No tool calling yet - just get chat working

### Phase 2: Model Management
- Import models from local storage
- Download from Hugging Face with progress
- Model library with delete functionality
- Model switching

### Phase 3: Tool Calling
- Implement 3-4 essential tools (SMS, phone, location, camera)
- Permission handling
- Tool confirmation dialogs

### Phase 4: Polish
- Dark/light theme
- Settings screen
- Chat history
- Error handling improvements

## Dependencies

### Gradle Dependencies

```kotlin
// Jetpack Compose
implementation("androidx.compose.ui:ui:1.6.0")
implementation("androidx.compose.material3:material3:1.2.0")
implementation("androidx.compose.ui:ui-tooling-preview:1.6.0")
implementation("androidx.activity:activity-compose:1.8.2")

// ViewModel and Lifecycle
implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")

// Navigation
implementation("androidx.navigation:navigation-compose:2.7.6")

// Hilt
implementation("com.google.dagger:hilt-android:2.50")
kapt("com.google.dagger:hilt-compiler:2.50")
implementation("androidx.hilt:hilt-navigation-compose:1.1.0")

// Room
implementation("androidx.room:room-runtime:2.6.1")
implementation("androidx.room:room-ktx:2.6.1")
kapt("androidx.room:room-compiler:2.6.1")

// DataStore
implementation("androidx.datastore:datastore-preferences:1.0.0")

// Coroutines
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

// Markdown Rendering
implementation("com.halilibo.compose-richtext:richtext-ui:0.17.0")
implementation("com.halilibo.compose-richtext:richtext-commonmark:0.17.0")

// JSON Parsing
implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.2")

// Testing
testImplementation("io.kotest:kotest-runner-junit5:5.8.0")
testImplementation("io.kotest:kotest-assertions-core:5.8.0")
testImplementation("io.kotest:kotest-property:5.8.0")
testImplementation("io.mockk:mockk:1.13.9")
androidTestImplementation("androidx.compose.ui:ui-test-junit4:1.6.0")

// CameraX
implementation("androidx.camera:camera-camera2:1.3.1")
implementation("androidx.camera:camera-lifecycle:1.3.1")
implementation("androidx.camera:camera-view:1.3.1")
```

### Native Dependencies

**llama.cpp Android:**
- Use llama.cpp with Android NDK bindings (more mature than ollama.cpp)
- Include prebuilt `.so` files for arm64-v8a and armeabi-v7a
- JNI wrapper for model loading and inference
- Download from: https://github.com/ggerganov/llama.cpp
- Prebuilt binaries will be included in the project

**Note for Implementation:**
When starting implementation, we'll include instructions for:
1. Downloading prebuilt llama.cpp Android binaries
2. Setting up JNI bindings
3. Testing with a small model (Phi-3-mini-4k-instruct Q4_K_M ~2.3GB)

## Security Considerations

1. **Model Sandboxing**: Models run in isolated process with limited system access
2. **Permission Gating**: All dangerous permissions require explicit user approval
3. **Tool Confirmation**: User confirms each tool execution with clear description
4. **Data Encryption**: Chat history encrypted at rest using Android Keystore
5. **No Network Access**: Inference engine has no network permissions
6. **Secure Storage**: Model files stored in app-private directory
7. **Input Validation**: All tool arguments validated before execution
8. **Rate Limiting**: Tool execution rate-limited to prevent abuse

## Performance Optimizations

1. **Lazy Loading**: Messages loaded in pages, not all at once
2. **Model Caching**: Keep model in memory across conversations
3. **GPU Acceleration**: Use Vulkan/OpenCL when available
4. **Quantization**: Support Q4/Q5 quantization for smaller memory footprint
5. **Background Processing**: Inference runs on background thread
6. **UI Optimization**: Compose recomposition optimized for streaming text
7. **Memory Management**: Aggressive memory cleanup when app backgrounded
8. **Token Batching**: Batch UI updates for smoother streaming (10-20ms intervals)
