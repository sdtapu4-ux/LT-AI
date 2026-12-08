package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AnimationSettings
import com.example.ui.theme.PerformanceMode
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ltAiDataStore by preferencesDataStore(name = "lt_ai_settings")

data class AppPreferencesState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val animationSettings: AnimationSettings = AnimationSettings(),
    val textScale: Float = 1.0f,
    val backendUrl: String = "",
    val searchApiConfigured: Boolean = false,
    val authToken: String = "",
    val userDisplayName: String = "LT Explorer",
    val userEmail: String = "",
    val isLoggedIn: Boolean = false,
    val isDemoMode: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val preferredLanguage: String = "AUTO", // AUTO | EN | BN
    val voiceSpeed: Float = 1.0f,
    val voiceLanguage: String = "bn-BD",
    val memoryEnabled: Boolean = true,
    val activeModelId: String = "lt-ai-qwen2.5-7b",
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val maxOutputTokens: Int = 2048,
    val autoRetryCount: Int = 2
)

class LtAiPreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ANIM_ENABLED = booleanPreferencesKey("anim_enabled")
        val ANIM_INTENSITY = floatPreferencesKey("anim_intensity")
        val ANIM_SPEED = floatPreferencesKey("anim_speed")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val LIGHTING_INTENSITY = floatPreferencesKey("lighting_intensity")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val PERF_MODE = stringPreferencesKey("perf_mode")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val BACKEND_URL = stringPreferencesKey("backend_url")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val IS_DEMO_MODE = booleanPreferencesKey("is_demo_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val PREFERRED_LANG = stringPreferencesKey("preferred_lang")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_LANG = stringPreferencesKey("voice_lang")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val ACTIVE_MODEL_ID = stringPreferencesKey("active_model_id")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val TOP_P = floatPreferencesKey("top_p")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val AUTO_RETRY = intPreferencesKey("auto_retry")
    }

    val stateFlow: Flow<AppPreferencesState> = context.ltAiDataStore.data.map { prefs ->
        val theme = runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: "DARK") }.getOrDefault(ThemeMode.DARK)
        val perf = runCatching { PerformanceMode.valueOf(prefs[Keys.PERF_MODE] ?: "BALANCED") }.getOrDefault(PerformanceMode.BALANCED)
        val backendUrl = prefs[Keys.BACKEND_URL] ?: ""
        AppPreferencesState(
            themeMode = theme,
            animationSettings = AnimationSettings(
                enabled = prefs[Keys.ANIM_ENABLED] ?: true,
                intensity = prefs[Keys.ANIM_INTENSITY] ?: 0.85f,
                motionSpeed = prefs[Keys.ANIM_SPEED] ?: 1.0f,
                reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
                lightingIntensity = prefs[Keys.LIGHTING_INTENSITY] ?: 0.8f,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                performanceMode = perf
            ),
            textScale = prefs[Keys.TEXT_SCALE] ?: 1.0f,
            backendUrl = backendUrl,
            searchApiConfigured = backendUrl.isNotBlank(),
            authToken = prefs[Keys.AUTH_TOKEN] ?: "",
            userDisplayName = prefs[Keys.USER_NAME] ?: "LT Explorer",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            isDemoMode = prefs[Keys.IS_DEMO_MODE] ?: backendUrl.isBlank(),
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            preferredLanguage = prefs[Keys.PREFERRED_LANG] ?: "AUTO",
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 1.0f,
            voiceLanguage = prefs[Keys.VOICE_LANG] ?: "bn-BD",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            activeModelId = prefs[Keys.ACTIVE_MODEL_ID] ?: "lt-ai-qwen2.5-7b",
            temperature = prefs[Keys.TEMPERATURE] ?: 0.7f,
            topP = prefs[Keys.TOP_P] ?: 0.9f,
            maxOutputTokens = prefs[Keys.MAX_TOKENS] ?: 2048,
            autoRetryCount = prefs[Keys.AUTO_RETRY] ?: 2
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.ltAiDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateAnimationSettings(settings: AnimationSettings) {
        context.ltAiDataStore.edit {
            it[Keys.ANIM_ENABLED] = settings.enabled
            it[Keys.ANIM_INTENSITY] = settings.intensity
            it[Keys.ANIM_SPEED] = settings.motionSpeed
            it[Keys.REDUCED_MOTION] = settings.reducedMotion
            it[Keys.LIGHTING_INTENSITY] = settings.lightingIntensity
            it[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            it[Keys.PERF_MODE] = settings.performanceMode.name
        }
    }

    suspend fun setTextScale(scale: Float) {
        context.ltAiDataStore.edit { it[Keys.TEXT_SCALE] = scale }
    }

    suspend fun setBackendUrl(url: String) {
        context.ltAiDataStore.edit {
            it[Keys.BACKEND_URL] = url.trim().trimEnd('/')
            it[Keys.IS_DEMO_MODE] = url.isBlank()
        }
    }

    suspend fun setAuthSession(token: String, name: String, email: String) {
        context.ltAiDataStore.edit {
            it[Keys.AUTH_TOKEN] = token
            it[Keys.USER_NAME] = name
            it[Keys.USER_EMAIL] = email
            it[Keys.IS_LOGGED_IN] = token.isNotBlank()
            if (token.isNotBlank()) it[Keys.IS_DEMO_MODE] = false
        }
    }

    suspend fun clearAuthSession() {
        context.ltAiDataStore.edit {
            it[Keys.AUTH_TOKEN] = ""
            it[Keys.USER_EMAIL] = ""
            it[Keys.IS_LOGGED_IN] = false
        }
    }

    suspend fun setDemoMode(demo: Boolean) {
        context.ltAiDataStore.edit { it[Keys.IS_DEMO_MODE] = demo }
    }

    suspend fun setOnboardingCompleted() {
        context.ltAiDataStore.edit { it[Keys.ONBOARDING_DONE] = true }
    }

    suspend fun setPreferredLanguage(lang: String) {
        context.ltAiDataStore.edit { it[Keys.PREFERRED_LANG] = lang }
    }

    suspend fun setVoiceSettings(language: String, speed: Float) {
        context.ltAiDataStore.edit {
            it[Keys.VOICE_LANG] = language
            it[Keys.VOICE_SPEED] = speed
        }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.ltAiDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun setActiveModel(modelId: String) {
        context.ltAiDataStore.edit { it[Keys.ACTIVE_MODEL_ID] = modelId }
    }

    suspend fun setGenerationParams(temperature: Float, topP: Float, maxTokens: Int) {
        context.ltAiDataStore.edit {
            it[Keys.TEMPERATURE] = temperature
            it[Keys.TOP_P] = topP
            it[Keys.MAX_TOKENS] = maxTokens
        }
    }

    suspend fun setAutoRetryCount(count: Int) {
        context.ltAiDataStore.edit { it[Keys.AUTO_RETRY] = count.coerceIn(0, 5) }
    }
}
