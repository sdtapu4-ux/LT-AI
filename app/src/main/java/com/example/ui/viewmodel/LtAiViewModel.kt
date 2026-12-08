package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DeviceProfile
import com.example.core.DocumentAndMediaHelper
import com.example.core.RamTier
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.UsageRecordEntity
import com.example.data.repository.LtAiRepository
import com.example.domain.model.AttachmentItem
import com.example.domain.model.ModelConfig
import com.example.domain.model.ModelHealthState
import com.example.domain.model.SearchResultItem
import com.example.ui.theme.AnimationSettings
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class LtAiViewModel(
    application: Application,
    val repository: LtAiRepository
) : AndroidViewModel(application) {

    val voiceController = VoiceController(application)
    val deviceRamMb: Long = DeviceProfile.getTotalRamMb(application)
    val ramTier: RamTier = DeviceProfile.detectRamTier(application)

    val preferences: StateFlow<AppPreferencesState> = repository.preferences.stateFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppPreferencesState())

    val isOnline: StateFlow<Boolean> = repository.networkMonitor.isOnlineFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val models: StateFlow<List<ModelConfig>> = repository.modelManager.registry.modelsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val modelHealthStates: StateFlow<Map<String, ModelHealthState>> = repository.modelManager.healthStates

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = _searchQuery
        .flatMapLatest { q ->
            if (q.isBlank()) repository.allConversations
            else repository.searchConversations(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val activeConversation: StateFlow<ConversationEntity?> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeConversation(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val documents: StateFlow<List<DocumentEntity>> = repository.documents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val usageRecords: StateFlow<List<UsageRecordEntity>> = repository.usageRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText.asStateFlow()

    private val _attachments = MutableStateFlow<List<AttachmentItem>>(emptyList())
    val attachments: StateFlow<List<AttachmentItem>> = _attachments.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _webSearchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val webSearchResults: StateFlow<List<SearchResultItem>> = _webSearchResults.asStateFlow()

    private val _webSearchMessage = MutableStateFlow<String?>(null)
    val webSearchMessage: StateFlow<String?> = _webSearchMessage.asStateFlow()

    private val _isSearchingWeb = MutableStateFlow(false)
    val isSearchingWeb: StateFlow<Boolean> = _isSearchingWeb.asStateFlow()

    private val _voiceHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val voiceHistory: StateFlow<List<Pair<String, String>>> = _voiceHistory.asStateFlow()

    private var activeGenerationJob: Job? = null

    init {
        viewModelScope.launch {
            if (ramTier == RamTier.LOW_3GB || ramTier == RamTier.STANDARD_4GB) {
                val cur = preferences.value
                if (cur.animationSettings.performanceMode != com.example.ui.theme.PerformanceMode.PERFORMANCE) {
                    repository.preferences.updateAnimationSettings(
                        cur.animationSettings.copy(performanceMode = com.example.ui.theme.PerformanceMode.PERFORMANCE)
                    )
                }
            }
            refreshModelHealth()
        }
        viewModelScope.launch {
            isOnline.collect { online ->
                if (online) {
                    val synced = repository.syncPendingQueue()
                    if (synced > 0) {
                        _statusBanner.value = "Connection restored • Synced $synced queued item(s)."
                    }
                }
            }
        }
    }

    fun clearStatusBanner() { _statusBanner.value = null }

    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun openConversation(conversationId: String?) {
        viewModelScope.launch {
            val conv = if (conversationId.isNullOrBlank()) {
                repository.createConversation()
            } else {
                _activeConversationId.value = conversationId
                null
            }
            if (conv != null) {
                _activeConversationId.value = conv.id
                _composerText.value = conv.draftText
            } else if (conversationId != null) {
                _composerText.value = activeConversation.value?.draftText.orEmpty()
            }
        }
    }

    fun startNewChatWithPrompt(title: String, prompt: String, onReady: (String) -> Unit) {
        viewModelScope.launch {
            val conv = repository.createConversation(title = title)
            _activeConversationId.value = conv.id
            _composerText.value = prompt
            onReady(conv.id)
        }
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
        _activeConversationId.value?.let { id ->
            viewModelScope.launch { repository.saveDraft(id, text) }
        }
    }

    fun addImageAttachment(uri: Uri) {
        viewModelScope.launch {
            val (name, mime, size) = DocumentAndMediaHelper.getFileMetadata(getApplication(), uri)
            val placeholderId = UUID.randomUUID().toString()
            _attachments.value = _attachments.value + AttachmentItem(
                id = placeholderId,
                uriString = uri.toString(),
                name = name,
                mimeType = mime,
                sizeBytes = size,
                isImage = true,
                uploadProgress = 0.35f
            )
            val encoded = DocumentAndMediaHelper.compressImageToBase64(getApplication(), uri)
            encoded.onSuccess { base64 ->
                _attachments.value = _attachments.value.map {
                    if (it.id == placeholderId) it.copy(base64Image = base64, uploadProgress = 1f) else it
                }
            }.onFailure { err ->
                _attachments.value = _attachments.value.filterNot { it.id == placeholderId }
                _statusBanner.value = err.message ?: "Image processing failed"
            }
        }
    }

    fun addDocumentAttachment(uri: Uri) {
        viewModelScope.launch {
            val placeholderId = UUID.randomUUID().toString()
            val (name, mime, size) = DocumentAndMediaHelper.getFileMetadata(getApplication(), uri)
            _attachments.value = _attachments.value + AttachmentItem(
                id = placeholderId,
                uriString = uri.toString(),
                name = name,
                mimeType = mime,
                sizeBytes = size,
                isImage = false,
                uploadProgress = 0.4f
            )
            repository.ingestDocument(uri)
                .onSuccess { doc ->
                    _attachments.value = _attachments.value.map {
                        if (it.id == placeholderId) {
                            it.copy(extractedText = doc.extractedPreview, uploadProgress = 1f)
                        } else it
                    }
                    _statusBanner.value = "Indexed ${doc.fileName} (${doc.chunkCount} chunks)"
                }
                .onFailure { err ->
                    _attachments.value = _attachments.value.filterNot { it.id == placeholderId }
                    _statusBanner.value = err.message ?: "Failed to read file"
                }
        }
    }

    fun removeAttachment(id: String) {
        _attachments.value = _attachments.value.filterNot { it.id == id }
    }

    fun sendCurrentMessage(overrideText: String? = null) {
        val text = (overrideText ?: _composerText.value).trim()
        val currentAttachments = _attachments.value
        if (text.isBlank() && currentAttachments.isEmpty()) return

        val convId = _activeConversationId.value ?: run {
            viewModelScope.launch {
                val created = repository.createConversation(title = text.take(40).ifBlank { "LT AI Chat" })
                _activeConversationId.value = created.id
                launchSend(created.id, text, currentAttachments)
            }
            return
        }
        launchSend(convId, text, currentAttachments)
    }

    private fun launchSend(convId: String, text: String, atts: List<AttachmentItem>) {
        if (_isGenerating.value) return
        _composerText.value = ""
        _attachments.value = emptyList()
        _isGenerating.value = true

        val imageB64 = atts.firstOrNull { it.isImage }?.base64Image?.takeIf { it.isNotBlank() }
        val docCtx = atts.filter { !it.isImage && it.extractedText.isNotBlank() }
            .joinToString("\n\n") { "File: ${it.name}\n${it.extractedText}" }
        val attSummary = atts.joinToString(", ") { it.name }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            repository.sendMessageAndStream(
                conversationId = convId,
                userText = text.ifBlank { "Analyze attached item(s): $attSummary" },
                attachmentSummary = attSummary,
                imageBase64 = imageB64,
                documentContext = docCtx,
                onToken = { _, _ -> },
                onFinished = { _isGenerating.value = false },
                onError = { msg ->
                    _isGenerating.value = false
                    _statusBanner.value = msg
                }
            )
        }
    }

    fun stopGeneration() {
        activeGenerationJob?.cancel()
        _isGenerating.value = false
        viewModelScope.launch { repository.cancelActiveGeneration() }
    }

    fun regenerateLastResponse(assistantMessage: MessageEntity) {
        val messages = activeMessages.value
        val idx = messages.indexOfFirst { it.id == assistantMessage.id }
        val precedingUser = messages.take(idx.coerceAtLeast(0)).lastOrNull { it.role == "user" } ?: return
        viewModelScope.launch {
            repository.deleteMessagesAfter(assistantMessage.conversationId, precedingUser.createdAt)
            launchSend(assistantMessage.conversationId, precedingUser.content, emptyList())
        }
    }

    fun editAndResendUserMessage(userMessage: MessageEntity, updatedText: String) {
        if (updatedText.isBlank()) return
        viewModelScope.launch {
            repository.deleteMessagesAfter(userMessage.conversationId, userMessage.createdAt - 1)
            launchSend(userMessage.conversationId, updatedText.trim(), emptyList())
        }
    }

    fun renameConversation(id: String, title: String) {
        viewModelScope.launch { repository.renameConversation(id, title) }
    }

    fun togglePin(id: String) {
        viewModelScope.launch { repository.togglePinConversation(id) }
    }

    fun toggleArchive(id: String) {
        viewModelScope.launch { repository.toggleArchiveConversation(id) }
    }

    fun setFolder(id: String, folder: String) {
        viewModelScope.launch { repository.updateConversationFolder(id, folder) }
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == id) _activeConversationId.value = null
            repository.deleteConversation(id)
        }
    }

    fun ingestDocumentFromPicker(uri: Uri) {
        viewModelScope.launch {
            repository.ingestDocument(uri)
                .onSuccess { _statusBanner.value = "Document ready: ${it.fileName}" }
                .onFailure { _statusBanner.value = it.message ?: "Document ingestion failed" }
        }
    }

    fun deleteDocument(doc: DocumentEntity) {
        viewModelScope.launch { repository.deleteDocument(doc) }
    }

    fun addMemory(category: String, content: String) {
        viewModelScope.launch { repository.addMemory(category, content) }
    }

    fun toggleMemory(memory: MemoryEntity) {
        viewModelScope.launch { repository.toggleMemory(memory) }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch { repository.deleteMemory(id) }
    }

    fun runWebSearch(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _isSearchingWeb.value = true
            _webSearchMessage.value = null
            repository.searchWeb(query)
                .onSuccess { (configured, results) ->
                    _webSearchResults.value = results
                    if (!configured) {
                        _webSearchMessage.value = "Web Search provider is not configured on backend. Configure SEARCH_API_KEY in backend .env."
                    } else if (results.isEmpty()) {
                        _webSearchMessage.value = "No verified search results returned for \"$query\"."
                    }
                }
                .onFailure { err ->
                    _webSearchResults.value = emptyList()
                    _webSearchMessage.value = err.message ?: "Web search unavailable"
                }
            _isSearchingWeb.value = false
        }
    }

    fun sendVoiceTurn(spokenText: String) {
        val convId = _activeConversationId.value
        viewModelScope.launch {
            val targetId = convId ?: repository.createConversation(title = "Voice: ${spokenText.take(28)}").id
            _activeConversationId.value = targetId
            var latestReply = ""
            _isGenerating.value = true
            repository.sendMessageAndStream(
                conversationId = targetId,
                userText = spokenText,
                onToken = { _, full -> latestReply = full },
                onFinished = {
                    _isGenerating.value = false
                    _voiceHistory.value = listOf(spokenText to latestReply) + _voiceHistory.value
                    val prefs = preferences.value
                    voiceController.speak(latestReply.replace("**", ""), prefs.voiceLanguage, prefs.voiceSpeed)
                },
                onError = { err ->
                    _isGenerating.value = false
                    _statusBanner.value = err
                }
            )
        }
    }

    fun refreshModelHealth() {
        viewModelScope.launch { repository.modelManager.refreshAllHealth() }
    }

    fun selectModel(model: ModelConfig) {
        val prefs = preferences.value
        if (!repository.selectModelIfAvailable(model, prefs)) {
            _statusBanner.value = "Cannot switch to '${model.displayName}': model is unavailable or not installed."
            return
        }
        viewModelScope.launch {
            repository.preferences.setActiveModel(model.id)
            _statusBanner.value = "Active model set to ${model.displayName}"
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferences.setThemeMode(mode) }
    }

    fun updateAnimationSettings(settings: AnimationSettings) {
        viewModelScope.launch { repository.preferences.updateAnimationSettings(settings) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { repository.preferences.setTextScale(scale) }
    }

    fun setBackendUrl(url: String) {
        viewModelScope.launch {
            repository.preferences.setBackendUrl(url)
            refreshModelHealth()
        }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferences.setDemoMode(enabled)
            refreshModelHealth()
        }
    }

    fun setOnboardingCompleted() {
        viewModelScope.launch { repository.preferences.setOnboardingCompleted() }
    }

    fun setPreferredLanguage(lang: String) {
        viewModelScope.launch { repository.preferences.setPreferredLanguage(lang) }
    }

    fun setVoiceSettings(lang: String, speed: Float) {
        viewModelScope.launch { repository.preferences.setVoiceSettings(lang, speed) }
    }

    fun setMemoryEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setMemoryEnabled(enabled) }
    }

    fun setGenerationParams(temp: Float, topP: Float, maxTokens: Int) {
        viewModelScope.launch { repository.preferences.setGenerationParams(temp, topP, maxTokens) }
    }

    fun setAutoRetryCount(count: Int) {
        viewModelScope.launch { repository.preferences.setAutoRetryCount(count) }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            repository.login(email, password)
                .onSuccess { _statusBanner.value = "Signed in to LT AI" }
                .onFailure { _statusBanner.value = it.message ?: "Sign in failed" }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            repository.register(name, email, password)
                .onSuccess { _statusBanner.value = "Account created" }
                .onFailure { _statusBanner.value = it.message ?: "Registration failed" }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _statusBanner.value = "Signed out"
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            _activeConversationId.value = null
            repository.clearAllHistory()
            _statusBanner.value = "Conversation history cleared"
        }
    }

    suspend fun exportAllDataText(): String = repository.exportAllDataText()

    override fun onCleared() {
        super.onCleared()
        voiceController.release()
    }
}
