package com.example

import com.example.ai.GenerationManager
import com.example.ai.LocalDemoFallbackGenerator
import com.example.ai.ModelHealthChecker
import com.example.ai.ModelRegistry
import com.example.ai.RemoteInferenceAdapter
import com.example.ai.StreamingManager
import com.example.data.remote.SseStreamingClient
import com.example.data.remote.StreamEvent
import com.example.domain.model.ModelAvailabilityStatus
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LtAiUnitTests {

    @Test
    fun `model registry contains open-weight models and checks vision capability`() {
        val registry = ModelRegistry()
        val textModel = registry.findById("lt-ai-qwen2.5-7b")!!
        val visionModel = registry.findById("lt-ai-qwen2.5-vl-7b")!!
        assertEquals(false, textModel.capabilities.supportsVision)
        assertEquals(true, visionModel.capabilities.supportsVision)
        assertEquals("Apache-2.0", textModel.licenseName)
    }

    @Test
    fun `generation manager rejects image input when active model lacks vision`() = runTest {
        val registry = ModelRegistry()
        val textModel = registry.findById("lt-ai-qwen2.5-7b")!!
        val healthChecker = ModelHealthChecker({ null }, { "" }, { 8192L })
        val remote = RemoteInferenceAdapter(SseStreamingClient(OkHttpClient()), { "" }, { null }, healthChecker)
        val gen = GenerationManager(remote, LocalDemoFallbackGenerator(), StreamingManager())

        val events = gen.generate(
            model = textModel,
            conversationId = "c1",
            prompt = "Describe image",
            history = emptyList(),
            language = "EN",
            imageBase64 = "abc123",
            isDemoMode = true,
            isOnline = true
        ).toList()

        assertTrue(events.first() is StreamEvent.Error)
        assertTrue((events.first() as StreamEvent.Error).message.contains("cannot process images"))
    }

    @Test
    fun `generation manager refuses remote generation when offline and not in demo mode`() = runTest {
        val registry = ModelRegistry()
        val textModel = registry.findById("lt-ai-qwen2.5-7b")!!
        val healthChecker = ModelHealthChecker({ null }, { "https://example.com" }, { 8192L })
        val remote = RemoteInferenceAdapter(SseStreamingClient(OkHttpClient()), { "https://example.com" }, { null }, healthChecker)
        val gen = GenerationManager(remote, LocalDemoFallbackGenerator(), StreamingManager())

        val events = gen.generate(
            model = textModel,
            conversationId = "c1",
            prompt = "Hello",
            history = emptyList(),
            language = "EN",
            imageBase64 = null,
            isDemoMode = false,
            isOnline = false
        ).toList()

        assertTrue(events.first() is StreamEvent.Error)
        assertTrue((events.first() as StreamEvent.Error).message.contains("No internet"))
    }

    @Test
    fun `health checker marks local 3B GGUF unavailable below 6GB RAM`() = runTest {
        val registry = ModelRegistry()
        val localModel = registry.findById("llama-3.2-3b-local")!!
        val checker = ModelHealthChecker({ null }, { "" }, { 3072L })
        val state = checker.checkModelHealth(localModel)
        assertEquals(ModelAvailabilityStatus.UNAVAILABLE, state.status)
    }
}
