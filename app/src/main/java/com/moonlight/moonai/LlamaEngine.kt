package com.moonlight.moonai

/**
 * Callback interface for streaming token generation
 */
fun interface TokenCallback {
    fun onToken(token: String)
}

/**
 * JNI wrapper for llama.cpp inference engine
 */
object LlamaEngine {
    init {
        System.loadLibrary("moonai-engine")
    }

    /**
     * Load a GGUF model from file
     * @param modelPath Absolute path to the .gguf model file
     * @param nCtx Context size (default: 512)
     * @param nThreads Number of threads for inference (default: 4)
     * @param nGpuLayers Number of layers to offload to GPU (default: 0)
     * @return Model instance pointer, or 0 if loading failed
     */
    external fun loadModel(
        modelPath: String,
        nCtx: Int = 512,
        nThreads: Int = 4,
        nGpuLayers: Int = 0
    ): Long

    /**
     * Free a loaded model and release resources
     * @param instancePtr Model instance pointer returned by loadModel
     */
    external fun freeModel(instancePtr: Long)

    /**
     * Generate text from a prompt with token streaming
     * @param instancePtr Model instance pointer
     * @param prompt Input text prompt
     * @param maxTokens Maximum number of tokens to generate (default: 512)
     * @param temperature Sampling temperature (default: 0.7)
     * @param callback Optional callback for streaming tokens as they're generated
     * @return Complete generated text
     */
    external fun generate(
        instancePtr: Long,
        prompt: String,
        maxTokens: Int = 512,
        temperature: Float = 0.7f,
        callback: TokenCallback? = null
    ): String

    /**
     * Stop ongoing generation (if supported)
     * @param instancePtr Model instance pointer
     */
    external fun stopGeneration(instancePtr: Long)

    /**
     * Apply the model's embedded chat template to format messages
     * @param instancePtr Model instance pointer
     * @param messages Array of ChatMessage objects
     * @return Formatted prompt string ready for generation
     */
    external fun applyTemplate(instancePtr: Long, messages: Array<com.moonlight.moonai.data.ChatMessage>): String
}