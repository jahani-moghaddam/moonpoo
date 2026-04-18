# Implementation Plan: Offline AI Assistant (Ollandroid)

## Overview

This implementation plan focuses on building a production-ready Android app that works out of the box. The approach prioritizes getting a working chat interface with local LLM inference first, then adding model management and tool calling. Each task builds incrementally toward a fully functional app.

## Tasks

- [x] 1. Set up project dependencies and basic structure
  - Add all required Gradle dependencies (Compose, Room, Hilt, Coroutines)
  - Configure Hilt for dependency injection
  - Set up Room database with initial schema
  - Create basic app navigation structure
  - _Requirements: All (foundational)_

- [x] 2. Integrate llama.cpp for on-device inference
  - [x] 2.1 Download and integrate llama.cpp Android binaries
    - Download prebuilt llama.cpp `.so` files for arm64-v8a and armeabi-v7a
    - Place binaries in `src/main/jniLibs/` directory
    - Create CMakeLists.txt for JNI configuration
    - _Requirements: 3.1, 3.8_
  
  - [x] 2.2 Create JNI wrapper for llama.cpp
    - Write `LlamaCppEngine.kt` with native method declarations
    - Implement `llama_bridge.cpp` with model loading and inference functions
    - Add token streaming callback mechanism
    - Implemented: LlamaEngine (JNI), LlamaCppEngine (high-level wrapper), TokenCallback interface
    - _Requirements: 3.1, 3.2, 3.4_
  
  - [ ] 2.3 Write property test for model loading
    - **Property 18: Model Memory Persistence**
    - **Validates: Requirements 3.7**
  
  - [ ] 2.4 Write property test for token streaming
    - **Property 16: Token Streaming**
    - **Validates: Requirements 3.4**

- [x] 3. Build core chat UI with Compose
  - [x] 3.1 Create ChatScreen with message list and input
    - Implement `ChatScreen.kt` with LazyColumn for messages
    - Add message input field with send button
    - Create `MessageBubble.kt` composable for user/AI messages
    - Style with Material 3 theming
    - _Requirements: 2.1, 2.2, 2.3_
  
  - [x] 3.2 Implement ChatViewModel with message state
    - Create `ChatViewModel.kt` with StateFlow for messages
    - Handle user input and send message logic
    - Integrate with LlamaCppEngine for inference
    - Implement token streaming to UI
    - _Requirements: 2.3, 2.4, 3.4_
  
  - [x] 3.3 Add typing indicator and generation controls
    - Create `TypingIndicator.kt` composable
    - Add stop generation button
    - Show/hide indicator based on generation state
    - _Requirements: 2.4, 2.10_
  
  - [ ] 3.4 Write property test for message display
    - **Property 6: User Message Alignment**
    - **Property 7: AI Message Streaming**
    - **Validates: Requirements 2.2, 2.3**
  
  - [ ] 3.5 Write property test for typing indicator
    - **Property 8: Typing Indicator Lifecycle**
    - **Validates: Requirements 2.4**

- [ ] 4. Implement message persistence with Room
  - [ ] 4.1 Create database entities and DAOs
    - Define `MessageEntity`, `ChatEntity` in database package
    - Create `MessageDao` with insert, query, delete operations
    - Create `ChatDao` for chat management
    - Set up `AppDatabase` with migrations
    - _Requirements: 5.1, 5.2_
  
  - [ ] 4.2 Implement ChatRepository
    - Create `ChatRepository` interface and implementation
    - Add methods for saving/loading messages
    - Implement Flow-based message observation
    - Add chat CRUD operations
    - _Requirements: 5.1, 5.3, 5.4, 5.6_
  
  - [ ] 4.3 Write property test for message persistence
    - **Property 25: Message Persistence Round-Trip**
    - **Validates: Requirements 5.1, 5.4**
  
  - [ ] 4.4 Write property test for chat history sorting
    - **Property 26: Chat History Sorting**
    - **Validates: Requirements 5.3**

- [ ] 5. Checkpoint - Verify basic chat works end-to-end
  - Ensure all tests pass, ask the user if questions arise.
  - Test: Send message → Model generates response → Message saved → UI updates

- [ ] 6. Add markdown rendering for messages
  - [ ] 6.1 Integrate markdown library and render messages
    - Add Compose RichText dependency
    - Update `MessageBubble.kt` to render markdown
    - Support code blocks, lists, bold, italic
    - Test with various markdown inputs
    - _Requirements: 2.5_
  
  - [ ] 6.2 Write property test for markdown rendering
    - **Property 9: Markdown Rendering**
    - **Validates: Requirements 2.5**

- [ ] 7. Implement model management UI
  - [ ] 7.1 Create ModelLibraryScreen
    - Build `ModelLibraryScreen.kt` with model list
    - Display model name, size, quantization, description
    - Add delete button for each model
    - Create `ModelLibraryViewModel.kt` for state management
    - _Requirements: 1.5, 1.6_
  
  - [ ] 7.2 Create ImportModelScreen
    - Build `ImportModelScreen.kt` with import options
    - Add file picker for local GGUF files
    - Add Hugging Face URL input with download button
    - Show progress bar during download
    - _Requirements: 1.1, 1.2, 1.3_
  
  - [ ] 7.3 Write property test for model display
    - **Property 2: Model Display Completeness**
    - **Validates: Requirements 1.5**
  
  - [ ] 7.4 Write property test for model deletion
    - **Property 3: Model Deletion Cleanup**
    - **Validates: Requirements 1.6**

- [ ] 8. Implement model import and download logic
  - [ ] 8.1 Create ModelFileManager for file operations
    - Implement GGUF file validation
    - Add file copy to app storage
    - Calculate file size and extract metadata
    - _Requirements: 1.2, 1.8_
  
  - [ ] 8.2 Implement HuggingFaceDownloader
    - Create download service with progress tracking
    - Add file integrity verification (checksum)
    - Handle download errors and retries
    - Support resume on connection loss
    - _Requirements: 1.3, 1.4, 9.3, 9.6_
  
  - [ ] 8.3 Create ModelRepository
    - Implement model CRUD operations
    - Add model loading state management
    - Integrate with Room for model metadata
    - _Requirements: 1.2, 1.4, 1.5, 1.6_
  
  - [ ] 8.4 Write property test for GGUF validation
    - **Property 1: GGUF File Validation**
    - **Validates: Requirements 1.2, 1.8**
  
  - [ ] 8.5 Write property test for download progress
    - **Property 4: Download Progress Reporting**
    - **Validates: Requirements 1.3**

- [ ] 9. Add model selector and switching
  - [ ] 9.1 Create ModelSelector component
    - Build `ModelSelector.kt` dropdown/bottom sheet
    - Display available models
    - Handle model selection
    - Update top bar with current model name
    - _Requirements: 2.7, 2.8_
  
  - [ ] 9.2 Implement model switching logic
    - Unload current model from memory
    - Load selected model
    - Update UI state
    - Handle switching errors
    - _Requirements: 2.8, 3.7_
  
  - [ ] 9.3 Write property test for model switching
    - **Property 11: Model Switching**
    - **Validates: Requirements 2.8**

- [ ] 10. Checkpoint - Verify model management works
  - Ensure all tests pass, ask the user if questions arise.
  - Test: Import model → View in library → Switch models → Delete model

- [ ] 11. Implement tool calling infrastructure
  - [ ] 11.1 Create Tool domain models and interfaces
    - Define `Tool`, `ToolCall`, `ToolResult` data classes
    - Create `AndroidTool` interface for tool implementations
    - Define tool parameter schemas
    - _Requirements: 4.1_
  
  - [ ] 11.2 Implement FunctionCallingParser
    - Parse OpenAI-compatible function call JSON
    - Extract tool name and arguments
    - Handle parsing errors gracefully
    - _Requirements: 4.1_
  
  - [ ] 11.3 Create ToolRegistry and ToolExecutor
    - Build `ToolRegistry.kt` to register available tools
    - Implement `ToolExecutor.kt` for tool execution
    - Add tool result formatting
    - _Requirements: 4.3, 4.4, 4.13_
  
  - [ ] 11.4 Write property test for tool call parsing
    - **Property 20: Tool Call Parsing**
    - **Validates: Requirements 4.1**

- [ ] 12. Implement permission management
  - [ ] 12.1 Create PermissionManager
    - Build `PermissionManager.kt` for permission checks
    - Add permission request flow
    - Track granted/denied permissions
    - _Requirements: 6.1, 6.2, 6.3, 6.4, 6.5, 6.6, 6.7_
  
  - [ ] 12.2 Create permission dialog UI
    - Build `PermissionDialog.kt` composable
    - Show tool name and permission rationale
    - Add approve/deny buttons
    - _Requirements: 4.2, 6.1_
  
  - [ ] 12.3 Write property test for permission requests
    - **Property 21: Permission Request Before Tool Execution**
    - **Validates: Requirements 4.2, 6.1-6.7**

- [ ] 13. Implement core Android tools
  - [ ] 13.1 Implement SmsTool
    - Create `SmsTool.kt` with send SMS functionality
    - Request SEND_SMS permission
    - Handle SMS sending errors
    - _Requirements: 4.7, 6.4_
  
  - [ ] 13.2 Implement PhoneTool
    - Create `PhoneTool.kt` with call functionality
    - Request CALL_PHONE permission
    - Handle call initiation
    - _Requirements: 4.6, 6.3_
  
  - [ ] 13.3 Implement LocationTool
    - Create `LocationTool.kt` with GPS access
    - Request ACCESS_FINE_LOCATION permission
    - Get current coordinates
    - Handle location timeout
    - _Requirements: 4.8, 6.5_
  
  - [ ] 13.4 Implement CameraTool
    - Create `CameraTool.kt` with photo capture
    - Request CAMERA permission
    - Use CameraX to capture photo
    - Return file path
    - _Requirements: 4.5, 6.2_
  
  - [ ] 13.5 Write unit tests for each tool
    - Test SMS sending with valid number and message
    - Test phone call initiation
    - Test location retrieval
    - Test photo capture
    - _Requirements: 4.5, 4.6, 4.7, 4.8_
  
  - [ ] 13.6 Write property test for tool execution
    - **Property 22: Tool Execution on Approval**
    - **Property 23: Tool Denial Handling**
    - **Validates: Requirements 4.3, 4.4**

- [ ] 14. Integrate tool calling into chat flow
  - [ ] 14.1 Update inference loop for function calling
    - Detect function calls in model output
    - Parse tool calls and display to user
    - Execute approved tools
    - Feed results back to model
    - Continue conversation with tool results
    - _Requirements: 4.1, 4.2, 4.3, 4.4_
  
  - [ ] 14.2 Update UI for tool execution feedback
    - Show tool execution status in chat
    - Display tool results
    - Handle tool errors in UI
    - _Requirements: 4.13, 9.4_
  
  - [ ] 14.3 Write property test for tool error handling
    - **Property 24: Tool Execution Error Handling**
    - **Validates: Requirements 4.13, 9.4**

- [ ] 15. Checkpoint - Verify tool calling works end-to-end
  - Ensure all tests pass, ask the user if questions arise.
  - Test: Model requests tool → Permission dialog → User approves → Tool executes → Result shown

- [ ] 16. Add theme support and settings
  - [ ] 16.1 Implement dark/light theme
    - Update `Theme.kt` with dark/light color schemes
    - Add theme toggle in settings
    - Persist theme preference in DataStore
    - _Requirements: 2.9, 8.5_
  
  - [ ] 16.2 Create SettingsScreen
    - Build `SettingsScreen.kt` with preferences
    - Add theme selector
    - Add model parameter controls (temperature, max tokens)
    - Add system prompt input
    - _Requirements: 8.1, 8.2, 8.3, 8.4_
  
  - [ ] 16.3 Write property test for theme adaptation
    - **Property 12: Theme Adaptation**
    - **Validates: Requirements 2.9**
  
  - [ ] 16.4 Write property test for system prompt
    - **Property 33: System Prompt Application**
    - **Validates: Requirements 8.2**

- [ ] 17. Implement chat history UI
  - [ ] 17.1 Create ChatHistorySheet
    - Build `ChatHistorySheet.kt` bottom sheet
    - Display all chats sorted by date
    - Add new chat button
    - Add delete chat option
    - _Requirements: 5.2, 5.3, 5.5, 5.6_
  
  - [ ] 17.2 Implement chat export
    - Add export button to chat history
    - Generate JSON file with full conversation
    - Save to Downloads folder
    - _Requirements: 5.7_
  
  - [ ] 17.3 Write property test for conversation deletion
    - **Property 27: Conversation Deletion**
    - **Validates: Requirements 5.6**
  
  - [ ] 17.4 Write property test for chat export
    - **Property 28: Chat Export Completeness**
    - **Validates: Requirements 5.7**

- [ ] 18. Add accessibility features
  - [ ] 18.1 Add content descriptions to all UI elements
    - Update all composables with semantics
    - Test with TalkBack enabled
    - _Requirements: 10.1_
  
  - [ ] 18.2 Implement screen reader announcements
    - Announce new messages to TalkBack
    - Announce tool execution status
    - _Requirements: 10.5_
  
  - [ ] 18.3 Ensure keyboard navigation support
    - Test focus navigation through all screens
    - Add focus indicators
    - _Requirements: 10.3_
  
  - [ ] 18.4 Write property test for accessibility
    - **Property 38: Accessibility Content Descriptions**
    - **Property 42: Screen Reader Announcements**
    - **Validates: Requirements 10.1, 10.5**

- [ ] 19. Implement error handling and user feedback
  - [ ] 19.1 Add error states to all ViewModels
    - Display user-friendly error messages
    - Add retry mechanisms for recoverable errors
    - Log technical details for debugging
    - _Requirements: 9.1, 9.2, 9.4, 9.5_
  
  - [ ] 19.2 Handle resource constraints
    - Detect insufficient memory before loading models
    - Display storage space errors
    - Implement graceful degradation
    - _Requirements: 1.7, 3.3, 7.4_
  
  - [ ] 19.3 Write property test for error handling
    - **Property 17: Inference Error Handling**
    - **Property 37: Download Retry Capability**
    - **Validates: Requirements 3.6, 9.1, 9.2, 9.3**

- [ ] 20. Performance optimization and polish
  - [ ] 20.1 Optimize inference performance
    - Enable GPU acceleration when available
    - Implement CPU fallback
    - Add model memory management
    - _Requirements: 3.2, 7.3, 7.5_
  
  - [ ] 20.2 Optimize UI performance
    - Reduce recompositions in chat screen
    - Implement message pagination
    - Optimize token streaming updates
    - _Requirements: 2.3, 3.4_
  
  - [ ] 20.3 Write property test for GPU fallback
    - **Property 32: GPU Fallback**
    - **Validates: Requirements 7.5**

- [ ] 21. Final checkpoint - End-to-end testing
  - Ensure all tests pass, ask the user if questions arise.
  - Test complete user flow: Import model → Chat → Use tools → Switch models → Export chat
  - Verify app works on physical device
  - Test with different model sizes and quantizations

## Notes

- All tasks are required for comprehensive implementation
- Each task references specific requirements for traceability
- Checkpoints ensure incremental validation
- Property tests validate universal correctness properties (minimum 100 iterations each)
- Unit tests validate specific examples and edge cases
- Implementation will include detailed instructions for llama.cpp setup when starting task 2.1
- Testing framework: Kotest Property Testing for Kotlin/Android
