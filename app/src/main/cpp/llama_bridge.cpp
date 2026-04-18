#include <jni.h>
#include <android/log.h>
#include <string>
#include <vector>
#include <sstream>
#include <atomic>
#include "llama.h"

#define LOG_TAG "MoonAI"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO,  LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Structure to hold model and context together
struct LlamaInstance {
    llama_model *model;
    llama_context *ctx;
    llama_sampler *sampler;
    std::atomic<bool> should_stop{false};
};

extern "C" {

JNIEXPORT jlong JNICALL
Java_com_moonlight_moonai_LlamaEngine_loadModel(
        JNIEnv *env, jobject, jstring modelPath, jint nCtx, jint nThreads, jint nGpuLayers) {
    const char *path = env->GetStringUTFChars(modelPath, nullptr);
    LOGI("Loading model: %s", path);
    LOGI("Context size: %d, Threads: %d, GPU layers: %d", nCtx, nThreads, nGpuLayers);

    // Initialize llama backend
    llama_backend_init();

    // Set up model parameters
    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = nGpuLayers; // ✅ GPU offloading support

    // Load the model
    llama_model *model = llama_model_load_from_file(path, model_params);
    env->ReleaseStringUTFChars(modelPath, path);

    if (!model) {
        LOGE("Failed to load model");
        return 0;
    }

    // Set up context parameters
    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = nCtx;
    ctx_params.n_threads = nThreads;
    ctx_params.n_threads_batch = nThreads;

    // Create context
    llama_context *ctx = llama_init_from_model(model, ctx_params);
    if (!ctx) {
        LOGE("Failed to create context");
        llama_model_free(model);
        return 0;
    }

    // Create sampler with default parameters
    llama_sampler *sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.7f));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    // Create instance wrapper
    auto *instance = new LlamaInstance{model, ctx, sampler};
    LOGI("Model loaded successfully");
    return reinterpret_cast<jlong>(instance);
}

JNIEXPORT void JNICALL
Java_com_moonlight_moonai_LlamaEngine_freeModel(
        JNIEnv *env, jobject, jlong instancePtr) {
    auto *instance = reinterpret_cast<LlamaInstance *>(instancePtr);
    if (instance) {
        if (instance->sampler) llama_sampler_free(instance->sampler);
        if (instance->ctx) llama_free(instance->ctx);
        if (instance->model) llama_model_free(instance->model);
        delete instance;
        llama_backend_free();
        LOGI("Model freed");
    }
}

JNIEXPORT jstring JNICALL
Java_com_moonlight_moonai_LlamaEngine_generate(
        JNIEnv *env, jobject thiz, jlong instancePtr, jstring prompt, 
        jint maxTokens, jfloat temperature, jobject callback) {
    
    auto *instance = reinterpret_cast<LlamaInstance *>(instancePtr);
    if (!instance || !instance->model || !instance->ctx) {
        LOGE("Invalid instance");
        return env->NewStringUTF("");
    }

    const char *prompt_cstr = env->GetStringUTFChars(prompt, nullptr);
    if (!prompt_cstr) {
        LOGE("Failed to get prompt string");
        return env->NewStringUTF("");
    }
    
    size_t prompt_len = strlen(prompt_cstr);
    LOGI("Generating response for prompt (length: %zu)", prompt_len);
    
    // ✅ Validate prompt is not empty
    if (prompt_len == 0) {
        LOGE("Empty prompt provided");
        env->ReleaseStringUTFChars(prompt, prompt_cstr);
        return env->NewStringUTF("");
    }
    
    // ✅ Log first 100 chars for debugging
    char preview[101] = {0};
    strncpy(preview, prompt_cstr, 100);
    LOGI("Prompt preview: %s", preview);

    // Get vocab from model
    const llama_vocab *vocab = llama_model_get_vocab(instance->model);

    // Wrap tokenization in try-catch to handle llama.cpp internal exceptions
    std::vector<llama_token> tokens;
    int n_tokens = 0;
    
    try {
        LOGI("Starting tokenization phase 1 (count)...");
        
        // Phase 1: Count tokens needed
        // ✅ IMPORTANT: Negative return = required buffer size (NOT an error!)
        n_tokens = llama_tokenize(
            vocab,
            prompt_cstr,
            (int)prompt_len,  // Use explicit length
            nullptr,  // nullptr = just count
            0,
            true,   // add_special
            false   // parse_special
        );
        
        if (n_tokens == 0) {
            LOGE("Tokenization returned 0 tokens");
            env->ReleaseStringUTFChars(prompt, prompt_cstr);
            return env->NewStringUTF("");
        }
        
        // ✅ Negative value means "you need this many tokens" - convert to positive
        if (n_tokens < 0) {
            LOGI("Tokenizer needs %d tokens buffer", -n_tokens);
            n_tokens = -n_tokens;  // Convert to positive size
        }
        
        LOGI("Tokenization phase 1 result: %d tokens needed", n_tokens);
        
        LOGI("Starting tokenization phase 2 (fill)...");
        
        // Phase 2: Allocate and fill tokens (with extra margin for safety)
        tokens.resize(n_tokens + 32);
        n_tokens = llama_tokenize(
            vocab,
            prompt_cstr,
            (int)prompt_len,
            tokens.data(),
            (int32_t)tokens.size(),
            true,
            false
        );
        
        LOGI("Tokenization phase 2 result: %d tokens", n_tokens);
        
        if (n_tokens < 0) {
            LOGE("Failed to tokenize prompt in fill phase, error code: %d", n_tokens);
            env->ReleaseStringUTFChars(prompt, prompt_cstr);
            return env->NewStringUTF("");
        }
        
        if (n_tokens == 0) {
            LOGE("Tokenization returned 0 tokens in fill phase");
            env->ReleaseStringUTFChars(prompt, prompt_cstr);
            return env->NewStringUTF("");
        }
        
        tokens.resize(n_tokens);
        LOGI("Tokenized prompt into %d tokens successfully", n_tokens);
        
    } catch (const std::length_error &e) {
        LOGE("std::length_error during tokenization: %s", e.what());
        LOGE("Prompt length was: %zu", prompt_len);
        env->ReleaseStringUTFChars(prompt, prompt_cstr);
        return env->NewStringUTF("");
    } catch (const std::exception &e) {
        LOGE("Exception during tokenization: %s", e.what());
        env->ReleaseStringUTFChars(prompt, prompt_cstr);
        return env->NewStringUTF("");
    } catch (...) {
        LOGE("Unknown exception during tokenization");
        env->ReleaseStringUTFChars(prompt, prompt_cstr);
        return env->NewStringUTF("");
    }
    
    // Release prompt string after successful tokenization
    env->ReleaseStringUTFChars(prompt, prompt_cstr);

    // Update sampler temperature if different
    llama_sampler_free(instance->sampler);
    instance->sampler = llama_sampler_chain_init(llama_sampler_chain_default_params());
    llama_sampler_chain_add(instance->sampler, llama_sampler_init_temp(temperature));
    llama_sampler_chain_add(instance->sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(instance->sampler, llama_sampler_init_top_p(0.9f, 1));
    llama_sampler_chain_add(instance->sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    // Prepare batch
    llama_batch batch = llama_batch_get_one(tokens.data(), tokens.size());

    // Decode the prompt
    if (llama_decode(instance->ctx, batch) != 0) {
        LOGE("Failed to decode prompt");
        return env->NewStringUTF("");
    }

    // Get callback method
    jclass callbackClass = nullptr;
    jmethodID onTokenMethod = nullptr;
    if (callback) {
        callbackClass = env->GetObjectClass(callback);
        onTokenMethod = env->GetMethodID(callbackClass, "onToken", "(Ljava/lang/String;)V");
    }

    // Generate tokens
    std::string result;
    result.reserve(4096);  // Pre-allocate for better performance
    int n_generated = 0;
    
    // Reset stop flag
    instance->should_stop = false;
    
    try {
        while (n_generated < maxTokens && !instance->should_stop) {
            // Sample next token
            llama_token new_token = llama_sampler_sample(instance->sampler, instance->ctx, -1);
            
            // Check for end-of-generation tokens (EOS, EOT, etc.)
            if (llama_vocab_is_eog(vocab, new_token)) {
                LOGI("EOS token detected by llama_vocab_is_eog");
                break;
            }

            // Convert token to text - SAFE version with proper error handling
            char buf[512] = {0};  // Larger buffer for safety
            int n = llama_token_to_piece(vocab, new_token, buf, sizeof(buf), 0, true);
            
            // ✅ Critical safety check - prevents std::length_error crash
            if (n < 0) {
                LOGE("llama_token_to_piece failed (buffer too small?), n=%d", n);
                break;
            }
            
            if (n > 0) {
                std::string token_str(buf, n);  // Safe because n >= 0
                
                result += token_str;  // Add to accumulated result first
                
                // ✅ Check accumulated result for stop sequences (handles multi-token stops)
                if (result.find("<end_of_turn>") != std::string::npos ||
                    result.find("<|im_end|>") != std::string::npos) {
                    LOGI("Stop sequence detected in accumulated text");
                    // Remove the stop sequence from result
                    size_t pos = result.find("<end_of_turn>");
                    if (pos != std::string::npos) {
                        result = result.substr(0, pos);
                    }
                    pos = result.find("<|im_end|>");
                    if (pos != std::string::npos) {
                        result = result.substr(0, pos);
                    }
                    break;  // Stop generation - don't send this token
                }
                
                // ✅ Check for stop sequences in single token (fast path)
                if (token_str.find("<end_of_turn>") != std::string::npos ||
                    token_str.find("<|im_end|>") != std::string::npos ||
                    token_str.find("</s>") != std::string::npos) {
                    LOGI("Stop sequence detected in token: %s", token_str.c_str());
                    break;  // Stop generation - don't send this token
                }

                // Only send token to callback if we haven't detected a stop sequence
                if (callback && onTokenMethod) {
                    jstring jtoken = env->NewStringUTF(token_str.c_str());
                    env->CallVoidMethod(callback, onTokenMethod, jtoken);
                    env->DeleteLocalRef(jtoken);
                }
            }

            // Prepare next batch with the new token
            batch = llama_batch_get_one(&new_token, 1);
            if (llama_decode(instance->ctx, batch) != 0) {
                LOGE("Failed to decode token during generation");
                break;
            }

            n_generated++;
        }
    } catch (const std::length_error &e) {
        LOGE("std::length_error during generation: %s", e.what());
        LOGE("Generated %d tokens before crash", n_generated);
    } catch (const std::exception &e) {
        LOGE("Exception during generation: %s", e.what());
    } catch (...) {
        LOGE("Unknown exception during generation");
    }

    if (instance->should_stop) {
        LOGI("Generation stopped by user after %d tokens", n_generated);
    } else {
        LOGI("Generation finished: %d tokens generated", n_generated);
    }
    return env->NewStringUTF(result.c_str());
}

JNIEXPORT void JNICALL
Java_com_moonlight_moonai_LlamaEngine_stopGeneration(
        JNIEnv *env, jobject, jlong instancePtr) {
    auto *instance = reinterpret_cast<LlamaInstance *>(instancePtr);
    if (instance) {
        instance->should_stop = true;
        LOGI("Stop generation requested");
    }
}

JNIEXPORT jstring JNICALL
Java_com_moonlight_moonai_LlamaEngine_applyTemplate(
        JNIEnv *env, jobject, jlong instancePtr, jobjectArray messagesArray) {
    auto *instance = reinterpret_cast<LlamaInstance *>(instancePtr);
    if (!instance || !instance->model) {
        LOGE("Invalid instance");
        return env->NewStringUTF("");
    }

    jsize messageCount = env->GetArrayLength(messagesArray);
    if (messageCount == 0) {
        LOGI("Empty message array, returning minimal prompt");
        return env->NewStringUTF("<bos><start_of_turn>model\n");
    }

    // Get ChatMessage class fields
    jclass messageClass = env->FindClass("com/moonlight/moonai/data/ChatMessage");
    if (!messageClass) {
        LOGE("ChatMessage class not found");
        return env->NewStringUTF("");
    }
    
    jfieldID roleField = env->GetFieldID(messageClass, "role", "Ljava/lang/String;");
    jfieldID contentField = env->GetFieldID(messageClass, "content", "Ljava/lang/String;");

    // Temporary storage for strings (need to keep them alive during template application)
    std::vector<std::string> roleStrings;
    std::vector<std::string> contentStrings;
    roleStrings.reserve(messageCount);
    contentStrings.reserve(messageCount);

    for (jsize i = 0; i < messageCount; i++) {
        jobject messageObj = env->GetObjectArrayElement(messagesArray, i);
        
        jstring roleJStr = (jstring) env->GetObjectField(messageObj, roleField);
        jstring contentJStr = (jstring) env->GetObjectField(messageObj, contentField);
        
        const char *roleChars = env->GetStringUTFChars(roleJStr, nullptr);
        const char *contentChars = env->GetStringUTFChars(contentJStr, nullptr);
        
        roleStrings.emplace_back(roleChars);
        contentStrings.emplace_back(contentChars);
        
        env->ReleaseStringUTFChars(roleJStr, roleChars);
        env->ReleaseStringUTFChars(contentJStr, contentChars);
        env->DeleteLocalRef(roleJStr);
        env->DeleteLocalRef(contentJStr);
        env->DeleteLocalRef(messageObj);
    }

    // ✅ PROPER Gemma formatting with <bos> token
    std::stringstream manual_prompt;
    manual_prompt << "<bos>";  // ← Critical for Gemma models!
    
    for (size_t i = 0; i < roleStrings.size(); i++) {
        const std::string &role = roleStrings[i];
        const std::string &content = contentStrings[i];
        
        if (role == "user" || role == "system") {
            manual_prompt << "<start_of_turn>user\n" << content << "<end_of_turn>\n";
        } else if (role == "assistant" || role == "model") {
            manual_prompt << "<start_of_turn>model\n" << content << "<end_of_turn>\n";
        }
    }
    
    // Add the assistant turn opener
    manual_prompt << "<start_of_turn>model\n";
    
    std::string manual_str = manual_prompt.str();
    LOGI("Manual Gemma prompt generated, length: %zu", manual_str.length());
    LOGI("Manual prompt preview: %.120s", manual_str.c_str());
    return env->NewStringUTF(manual_str.c_str());
}

} // extern "C"