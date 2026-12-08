package com.example.ai

import com.example.data.remote.ChatMessageDto
import com.example.data.remote.ChatRequestDto
import com.example.data.remote.LtAiApiService
import com.example.data.remote.SseStreamingClient
import com.example.data.remote.StreamEvent
import com.example.domain.model.ModelAvailabilityStatus
import com.example.domain.model.ModelCapabilities
import com.example.domain.model.ModelConfig
import com.example.domain.model.ModelFormat
import com.example.domain.model.ModelHealthState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import java.util.UUID

interface AIModelProvider {
    val providerId: String
    fun supportedModels(): List<ModelConfig>
}

interface ModelAdapter {
    suspend fun checkHealth(modelId: String): ModelHealthState
    fun streamGenerate(
        model: ModelConfig,
        requestId: String,
        conversationId: String,
        prompt: String,
        history: List<ChatMessageDto>,
        language: String,
        imageBase64: String?
    ): Flow<StreamEvent>
}

class ModelRegistry : AIModelProvider {
    override val providerId: String = "lt-ai-open-ecosystem"

    private val defaultCatalog = listOf(
        ModelConfig(
            id = "lt-ai-qwen2.5-7b",
            displayName = "LT AI 1.0 • Qwen2.5-7B + LoRA",
            baseModel = "Qwen/Qwen2.5-7B-Instruct",
            adapterName = "lt-ai-bilingual-lora-v1",
            version = "1.0.0-lora",
            format = ModelFormat.SAFETENSORS_VLLM,
            sizeLabel = "14.2 GB (FP16) / 4.8 GB (AWQ)",
            contextLength = 32768,
            maxOutputTokens = 4096,
            licenseName = "Apache-2.0",
            capabilities = ModelCapabilities(
                supportsStreaming = true,
                supportsVision = false,
                supportsBengali = true,
                supportsCoding = true,
                supportsRag = true,
                supportsLocalGpu = false
            )
        ),
        ModelConfig(
            id = "lt-ai-qwen2.5-vl-7b",
            displayName = "LT AI Vision • Qwen2.5-VL-7B",
            baseModel = "Qwen/Qwen2.5-VL-7B-Instruct",
            adapterName = "lt-ai-vision-adapter-v1",
            version = "1.0.0-vl",
            format = ModelFormat.SAFETENSORS_VLLM,
            sizeLabel = "15.8 GB (FP16)",
            contextLength = 32768,
            maxOutputTokens = 4096,
            licenseName = "Apache-2.0",
            capabilities = ModelCapabilities(
                supportsStreaming = true,
                supportsVision = true,
                supportsBengali = true,
                supportsCoding = true,
                supportsRag = true,
                supportsLocalGpu = false
            )
        ),
        ModelConfig(
            id = "gemma-2-9b-it",
            displayName = "Gemma 2 9B Instruct",
            baseModel = "google/gemma-2-9b-it",
            adapterName = null,
            version = "2.0.0",
            format = ModelFormat.SAFETENSORS_VLLM,
            sizeLabel = "18.4 GB (BF16)",
            contextLength = 8192,
            maxOutputTokens = 2048,
            licenseName = "Gemma Terms of Use",
            capabilities = ModelCapabilities(
                supportsStreaming = true,
                supportsVision = false,
                supportsBengali = true,
                supportsCoding = true,
                supportsRag = true,
                supportsLocalGpu = false
            )
        ),
        ModelConfig(
            id = "llama-3.2-3b-local",
            displayName = "Llama 3.2 3B (Optional On-Device GGUF)",
            baseModel = "meta-llama/Llama-3.2-3B-Instruct",
            adapterName = null,
            version = "3.2-Q4_K_M",
            format = ModelFormat.GGUF_Q4_K_M,
            sizeLabel = "2.02 GB (External Import)",
            contextLength = 8192,
            maxOutputTokens = 2048,
            licenseName = "Llama 3.2 Community License",
            capabilities = ModelCapabilities(
                supportsStreaming = true,
                supportsVision = false,
                supportsBengali = false,
                supportsCoding = true,
                supportsRag = false,
                supportsLocalGpu = true
            ),
            isLocalOption = true
        )
    )

    private val _models = MutableStateFlow(defaultCatalog)
    val modelsFlow: StateFlow<List<ModelConfig>> = _models.asStateFlow()

    override fun supportedModels(): List<ModelConfig> = _models.value

    fun findById(id: String): ModelConfig? = _models.value.firstOrNull { it.id == id }

    fun updateFromRemote(remoteModels: List<ModelConfig>) {
        if (remoteModels.isNotEmpty()) {
            val localOnly = defaultCatalog.filter { it.isLocalOption }
            _models.value = remoteModels + localOnly
        }
    }
}

class ModelVersionManager {
    fun getAdapterVersionSummary(config: ModelConfig): String {
        return if (config.adapterName != null) {
            "Base: ${config.baseModel} | Adapter: ${config.adapterName} (${config.version})"
        } else {
            "Base: ${config.baseModel} (${config.version})"
        }
    }
}

class ModelHealthChecker(
    private val apiServiceProvider: () -> LtAiApiService?,
    private val backendUrlProvider: () -> String,
    private val deviceRamMbProvider: () -> Long
) {
    suspend fun checkModelHealth(config: ModelConfig): ModelHealthState {
        if (config.isLocalOption) {
            val ramMb = deviceRamMbProvider()
            return if (ramMb < 5800L) {
                ModelHealthState(
                    modelId = config.id,
                    status = ModelAvailabilityStatus.UNAVAILABLE,
                    backendReachable = false,
                    detail = "Insufficient RAM (${ramMb} MB). Local 3B GGUF requires >= 6 GB RAM."
                )
            } else {
                ModelHealthState(
                    modelId = config.id,
                    status = ModelAvailabilityStatus.LOCAL_NOT_INSTALLED,
                    backendReachable = false,
                    detail = "Optional GGUF model not imported. Import a user-owned .gguf file to run offline."
                )
            }
        }

        val baseUrl = backendUrlProvider()
        val api = apiServiceProvider()
        if (baseUrl.isBlank() || api == null) {
            return ModelHealthState(
                modelId = config.id,
                status = ModelAvailabilityStatus.UNAVAILABLE,
                backendReachable = false,
                detail = "Remote inference backend URL is not configured."
            )
        }

        val start = System.currentTimeMillis()
        return runCatching {
            val resp = api.getModelsStatus()
            val latency = System.currentTimeMillis() - start
            if (!resp.isSuccessful) {
                ModelHealthState(
                    modelId = config.id,
                    status = ModelAvailabilityStatus.UNAVAILABLE,
                    latencyMs = latency,
                    backendReachable = true,
                    detail = "Backend returned HTTP ${resp.code()}"
                )
            } else {
                val remote = resp.body()?.models?.firstOrNull { it.id == config.id }
                val available = remote?.status?.equals("AVAILABLE", ignoreCase = true) == true
                ModelHealthState(
                    modelId = config.id,
                    status = if (available) ModelAvailabilityStatus.AVAILABLE else ModelAvailabilityStatus.UNAVAILABLE,
                    latencyMs = latency,
                    backendReachable = true,
                    detail = if (available) "Online & healthy (${latency}ms)" else "Model not loaded on backend"
                )
            }
        }.getOrElse { err ->
            ModelHealthState(
                modelId = config.id,
                status = ModelAvailabilityStatus.UNAVAILABLE,
                backendReachable = false,
                detail = err.message ?: "Backend unreachable"
            )
        }
    }
}

class RemoteInferenceAdapter(
    private val sseClient: SseStreamingClient,
    private val backendUrlProvider: () -> String,
    private val authTokenProvider: () -> String?,
    private val healthChecker: ModelHealthChecker
) : ModelAdapter {
    override suspend fun checkHealth(modelId: String): ModelHealthState {
        return ModelHealthState(modelId, ModelAvailabilityStatus.UNAVAILABLE)
    }

    override fun streamGenerate(
        model: ModelConfig,
        requestId: String,
        conversationId: String,
        prompt: String,
        history: List<ChatMessageDto>,
        language: String,
        imageBase64: String?
    ): Flow<StreamEvent> {
        val baseUrl = backendUrlProvider()
        if (baseUrl.isBlank()) {
            return flow {
                emit(StreamEvent.Error("Remote backend URL is not configured. Open Settings -> Network to connect your LT AI server, or enable Local Demo Mode."))
            }
        }
        val dto = ChatRequestDto(
            conversation_id = conversationId,
            model_id = model.id,
            message = prompt,
            history = history,
            language = language,
            temperature = model.temperature,
            top_p = model.topP,
            max_tokens = model.maxOutputTokens,
            image_base64 = imageBase64,
            request_id = requestId
        )
        return sseClient.streamChat(baseUrl, authTokenProvider(), dto)
    }
}

class LocalDemoFallbackGenerator {
    fun streamDemoResponse(prompt: String, language: String, model: ModelConfig): Flow<StreamEvent> = flow {
        val isBengali = language == "BN" || prompt.any { it in '\u0980'..'\u09FF' }
        val reply = if (isBengali) {
            """
            **[স্থানীয় ডেমো মোড — রিমোট ব্যাকএন্ড সংযুক্ত নয়]**
            
            আপনার বার্তা: *"$prompt"*
            
            আমি **LT AI**। বর্তমানে অ্যাপটি **Local Demo Mode**-এ চলছে কারণ কোনো রিমোট FastAPI + vLLM/llama.cpp সার্ভার সংযুক্ত করা হয়নি।
            
            **আসল ওপেন-ওয়েট AI (${model.baseModel}) চালু করতে:**
            1. `backend/` সার্ভারটি চালু করুন (`uvicorn app.main:app`).
            2. **Settings → Network** থেকে ব্যাকএন্ড URL যোগ করুন।
            3. তারপর রিয়েল-টাইম SSE স্ট্রিমিং, Qdrant RAG এবং মাল্টিমডাল ভিশন ব্যবহার করুন।
            """.trimIndent()
        } else {
            """
            **[LOCAL DEMO MODE — Remote AI Backend Not Connected]**
            
            Received prompt: *"$prompt"*
            
            LT AI is currently running in **labeled Local Demo Mode** because no remote inference server URL is configured (or the device is offline). No fake cloud inference is simulated.
            
            **To activate real open-weight inference (${model.baseModel}):**
            - Start the Python FastAPI backend in `backend/` with vLLM or llama.cpp.
            - Enter your server URL in **Settings → Network**.
            - Model selected: `${model.displayName}` (`${model.licenseName}`).
            """.trimIndent()
        }
        val tokens = reply.split(" ")
        for (word in tokens) {
            emit(StreamEvent.Token("$word "))
            delay(18)
        }
        emit(StreamEvent.Done(reply))
    }
}

class StreamingManager {
    private val _activeRequestId = MutableStateFlow<String?>(null)
    val activeRequestId: StateFlow<String?> = _activeRequestId.asStateFlow()

    fun beginStream(): String {
        val id = UUID.randomUUID().toString()
        _activeRequestId.value = id
        return id
    }

    fun endStream() {
        _activeRequestId.value = null
    }
}

class GenerationManager(
    private val remoteAdapter: RemoteInferenceAdapter,
    private val demoGenerator: LocalDemoFallbackGenerator,
    val streamingManager: StreamingManager
) {
    fun generate(
        model: ModelConfig,
        conversationId: String,
        prompt: String,
        history: List<ChatMessageDto>,
        language: String,
        imageBase64: String?,
        isDemoMode: Boolean,
        isOnline: Boolean
    ): Flow<StreamEvent> {
        if (imageBase64 != null && !model.capabilities.supportsVision) {
            return flow {
                emit(
                    StreamEvent.Error(
                        "Active model '${model.displayName}' cannot process images. Please switch to 'LT AI Vision • Qwen2.5-VL-7B' in Model Center."
                    )
                )
            }
        }
        if (isDemoMode) {
            return demoGenerator.streamDemoResponse(prompt, language, model)
        }
        if (!isOnline) {
            return flow {
                emit(StreamEvent.Error("No internet connection. Your prompt was queued or saved locally—remote AI requires connectivity."))
            }
        }
        val requestId = streamingManager.beginStream()
        return remoteAdapter.streamGenerate(
            model = model,
            requestId = requestId,
            conversationId = conversationId,
            prompt = prompt,
            history = history,
            language = language,
            imageBase64 = imageBase64
        )
    }
}

class ModelManager(
    val registry: ModelRegistry,
    val healthChecker: ModelHealthChecker,
    val versionManager: ModelVersionManager
) {
    private val _healthStates = MutableStateFlow<Map<String, ModelHealthState>>(emptyMap())
    val healthStates: StateFlow<Map<String, ModelHealthState>> = _healthStates.asStateFlow()

    suspend fun refreshAllHealth() {
        val updated = mutableMapOf<String, ModelHealthState>()
        for (model in registry.supportedModels()) {
            updated[model.id] = healthChecker.checkModelHealth(model)
        }
        _healthStates.value = updated
    }

    fun isModelConfirmedAvailable(modelId: String, isDemoMode: Boolean): Boolean {
        if (isDemoMode) {
            val model = registry.findById(modelId) ?: return false
            return !model.isLocalOption
        }
        return _healthStates.value[modelId]?.status == ModelAvailabilityStatus.AVAILABLE
    }
}
