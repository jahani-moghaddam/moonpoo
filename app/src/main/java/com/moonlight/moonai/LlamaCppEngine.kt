package com.moonlight.moonai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * High-level wrapper for llama.cpp inference engine
 * Provides coroutine-based API with Flow for token streaming
 */
class LlamaCppEngine {
    private var instancePtr: Long = 0
    private var isLoaded = false

    /**
     * Load a GGUF model from file
     * @param modelFile The .gguf model file
     * @param contextSize Context window size (default: 512, reduced for mobile)
     * @param threads Number of CPU threads (default: 4, for performance cores)
     * @param gpuLayers Number of layers to offload to GPU (default: 0, CPU only)
     * @throws IllegalStateException if model is already loaded
     * @throws IllegalArgumentException if model file doesn't exist or loading fails
     */
    suspend fun loadModel(
        modelFile: File,
        contextSize: Int = 512,
        threads: Int = 4,
        gpuLayers: Int = 0
    ) = withContext(Dispatchers.IO) {
        if (isLoaded) {
            throw IllegalStateException("Model already loaded. Call unloadModel() first.")
        }

        if (!modelFile.exists()) {
            throw IllegalArgumentException("Model file does not exist: ${modelFile.absolutePath}")
        }

        instancePtr = LlamaEngine.loadModel(
            modelPath = modelFile.absolutePath,
            nCtx = contextSize,
            nThreads = threads,
            nGpuLayers = gpuLayers
        )

        if (instancePtr == 0L) {
            throw IllegalArgumentException("Failed to load model: ${modelFile.name}")
        }

        isLoaded = true
    }

    /**
     * Unload the current model and free resources
     */
    suspend fun unloadModel() = withContext(Dispatchers.IO) {
        if (isLoaded && instancePtr != 0L) {
            LlamaEngine.freeModel(instancePtr)
            instancePtr = 0
            isLoaded = false
        }
    }

    /**
     * Generate text from a prompt (blocking, returns complete result)
     * @param prompt Input text
     * @param maxTokens Maximum tokens to generate
     * @param temperature Sampling temperature (0.0 = deterministic, 1.0 = creative)
     * @return Generated text
     * @throws IllegalStateException if no model is loaded
     */
    suspend fun generate(
        prompt: String,
        maxTokens: Int = 512,
        temperature: Float = 0.7f
    ): String = withContext(Dispatchers.IO) {
        checkModelLoaded()
        LlamaEngine.generate(
            instancePtr = instancePtr,
            prompt = prompt,
            maxTokens = maxTokens,
            temperature = temperature,
            callback = null
        )
    }

    /**
     * Generate text with token streaming via Flow
     * @param prompt Input text
     * @param maxTokens Maximum tokens to generate
     * @param temperature Sampling temperature
     * @return Flow emitting tokens as they're generated
     * @throws IllegalStateException if no model is loaded
     */
    fun generateStream(
        prompt: String,
        maxTokens: Int = 512,
        temperature: Float = 0.7f
    ): Flow<String> = callbackFlow {
        checkModelLoaded()
        
        android.util.Log.i("LlamaCppEngine", "generateStream called with prompt length: ${prompt.length}")
        
        withContext(Dispatchers.IO) {
            try {
                android.util.Log.i("LlamaCppEngine", "Starting native generate call...")
                LlamaEngine.generate(
                    instancePtr = instancePtr,
                    prompt = prompt,
                    maxTokens = maxTokens,
                    temperature = temperature,
                    callback = TokenCallback { token ->
                        android.util.Log.d("LlamaCppEngine", "Token received: $token")
                        // Send token through channel (thread-safe)
                        val result = trySend(token)
                        if (result.isFailure) {
                            android.util.Log.e("LlamaCppEngine", "Failed to send token: ${result.exceptionOrNull()}")
                        }
                    }
                )
                android.util.Log.i("LlamaCppEngine", "Native generate call completed")
            } catch (e: Exception) {
                android.util.Log.e("LlamaCppEngine", "Error in generate", e)
                close(e)
            }
        }
        
        // Close the channel when generation is complete
        android.util.Log.i("LlamaCppEngine", "Closing channel")
        close()
        awaitClose {
            android.util.Log.i("LlamaCppEngine", "Channel closed")
        }
    }

    /**
     * Stop ongoing generation
     */
    fun stopGeneration() {
        if (isLoaded && instancePtr != 0L) {
            LlamaEngine.stopGeneration(instancePtr)
        }
    }

    /**
     * Check if a model is currently loaded
     */
    fun isModelLoaded(): Boolean = isLoaded

    /**
     * Apply the model's embedded chat template to format conversation history
     * @param messages List of chat messages
     * @return Formatted prompt string
     */
    suspend fun applyTemplate(messages: List<com.moonlight.moonai.data.ChatMessage>): String = withContext(Dispatchers.IO) {
        checkModelLoaded()
        LlamaEngine.applyTemplate(instancePtr, messages.toTypedArray())
    }

    private fun checkModelLoaded() {
        if (!isLoaded || instancePtr == 0L) {
            throw IllegalStateException("No model loaded. Call loadModel() first.")
        }
    }
}
