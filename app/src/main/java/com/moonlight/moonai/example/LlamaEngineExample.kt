package com.moonlight.moonai.example

import com.moonlight.moonai.LlamaCppEngine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import java.io.File

/**
 * Example usage of LlamaCppEngine
 * This demonstrates both blocking and streaming generation
 */
class LlamaEngineExample {

    suspend fun exampleBlockingGeneration() {
        val engine = LlamaCppEngine()
        
        try {
            // Load model
            val modelFile = File("/path/to/model.gguf")
            engine.loadModel(
                modelFile = modelFile,
                contextSize = 2048,
                threads = 4
            )
            
            // Generate text (blocking)
            val response = engine.generate(
                prompt = "Hello, how are you?",
                maxTokens = 256,
                temperature = 0.7f
            )
            
            println("Response: $response")
            
        } finally {
            // Always unload model to free resources
            engine.unloadModel()
        }
    }

    suspend fun exampleStreamingGeneration() {
        val engine = LlamaCppEngine()
        
        try {
            // Load model
            val modelFile = File("/path/to/model.gguf")
            engine.loadModel(modelFile)
            
            // Generate with streaming
            println("Streaming response:")
            engine.generateStream(
                prompt = "Write a short story about a robot:",
                maxTokens = 512,
                temperature = 0.8f
            ).onEach { token ->
                // Each token is emitted as it's generated
                print(token)
            }.collect()
            
            println("\n\nGeneration complete!")
            
        } finally {
            engine.unloadModel()
        }
    }

    suspend fun exampleWithStopGeneration() {
        val engine = LlamaCppEngine()
        
        try {
            val modelFile = File("/path/to/model.gguf")
            engine.loadModel(modelFile)
            
            // Start generation in background
            var tokenCount = 0
            engine.generateStream(
                prompt = "Count to 100:",
                maxTokens = 1000
            ).onEach { token ->
                print(token)
                tokenCount++
                
                // Stop after 50 tokens
                if (tokenCount >= 50) {
                    engine.stopGeneration()
                }
            }.collect()
            
        } finally {
            engine.unloadModel()
        }
    }
}
