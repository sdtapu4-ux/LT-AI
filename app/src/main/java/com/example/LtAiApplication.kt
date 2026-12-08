package com.example

import android.app.Application
import com.example.ai.GenerationManager
import com.example.ai.LocalDemoFallbackGenerator
import com.example.ai.ModelHealthChecker
import com.example.ai.ModelManager
import com.example.ai.ModelRegistry
import com.example.ai.ModelVersionManager
import com.example.ai.RemoteInferenceAdapter
import com.example.ai.StreamingManager
import com.example.core.DeviceProfile
import com.example.core.NetworkMonitor
import com.example.core.NotificationHelper
import com.example.data.local.LtAiDatabase
import com.example.data.local.LtAiPreferences
import com.example.data.remote.LtAiApiService
import com.example.data.remote.SseStreamingClient
import com.example.data.repository.LtAiRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class LtAiApplication : Application() {
    lateinit var repository: LtAiRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)

        val db = LtAiDatabase.getInstance(this)
        val preferences = LtAiPreferences(this)
        val networkMonitor = NetworkMonitor(this)

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        val sseClient = SseStreamingClient(okHttpClient)
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

        var cachedUrl = ""
        var cachedToken = ""
        runBlocking {
            val initial = preferences.stateFlow.first()
            cachedUrl = initial.backendUrl
            cachedToken = initial.authToken
        }

        val apiFactory: () -> LtAiApiService? = {
            if (cachedUrl.isBlank()) null
            else runCatching {
                val norm = if (cachedUrl.endsWith("/")) cachedUrl else "$cachedUrl/"
                Retrofit.Builder()
                    .baseUrl(norm)
                    .client(okHttpClient)
                    .addConverterFactory(MoshiConverterFactory.create(moshi))
                    .build()
                    .create(LtAiApiService::class.java)
            }.getOrNull()
        }

        val registry = ModelRegistry()
        val healthChecker = ModelHealthChecker(
            apiServiceProvider = apiFactory,
            backendUrlProvider = { runBlocking { preferences.stateFlow.first().backendUrl }.also { cachedUrl = it } },
            deviceRamMbProvider = { DeviceProfile.getTotalRamMb(this) }
        )
        val modelManager = ModelManager(
            registry = registry,
            healthChecker = healthChecker,
            versionManager = ModelVersionManager()
        )
        val remoteAdapter = RemoteInferenceAdapter(
            sseClient = sseClient,
            backendUrlProvider = { runBlocking { preferences.stateFlow.first().backendUrl }.also { cachedUrl = it } },
            authTokenProvider = { runBlocking { preferences.stateFlow.first().authToken }.also { cachedToken = it } },
            healthChecker = healthChecker
        )
        val generationManager = GenerationManager(
            remoteAdapter = remoteAdapter,
            demoGenerator = LocalDemoFallbackGenerator(),
            streamingManager = StreamingManager()
        )

        repository = LtAiRepository(
            context = this,
            db = db,
            preferences = preferences,
            networkMonitor = networkMonitor,
            okHttpClient = okHttpClient,
            modelManager = modelManager,
            generationManager = generationManager
        )
    }
}
