package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.ai.GenerationManager
import com.example.ai.ModelManager
import com.example.core.DocumentAndMediaHelper
import com.example.core.NetworkMonitor
import com.example.core.NotificationHelper
import com.example.data.local.AppPreferencesState
import com.example.data.local.ConversationEntity
import com.example.data.local.DocumentEntity
import com.example.data.local.LtAiDatabase
import com.example.data.local.LtAiPreferences
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.UsageRecordEntity
import com.example.data.remote.AuthRequestDto
import com.example.data.remote.CancelRequestDto
import com.example.data.remote.ChatMessageDto
import com.example.data.remote.LtAiApiService
import com.example.data.remote.StreamEvent
import com.example.domain.model.ModelConfig
import com.example.domain.model.SearchResultItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.UUID

class LtAiRepository(
    private val context: Context,
    private val db: LtAiDatabase,
    val preferences: LtAiPreferences,
    val networkMonitor: NetworkMonitor,
    private val okHttpClient: OkHttpClient,
    val modelManager: ModelManager,
    val generationManager: GenerationManager
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    fun buildApiService(baseUrl: String): LtAiApiService? {
        if (baseUrl.isBlank()) return null
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        return runCatching {
            Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(LtAiApiService::class.java)
        }.getOrNull()
    }

    val activeConversations: Flow<List<ConversationEntity>> =
        db.conversationDao().observeActiveConversations()

    val allConversations: Flow<List<ConversationEntity>> =
        db.conversationDao().observeAllConversations()

    val documents: Flow<List<DocumentEntity>> =
        db.documentDao().observeDocuments()

    val memories: Flow<List<MemoryEntity>> =
        db.memoryDao().observeMemories()

    val usageRecords: Flow<List<UsageRecordEntity>> =
        db.usageDao().observeUsage()

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        db.messageDao().observeMessages(conversationId)

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        db.conversationDao().observeById(conversationId)

    fun searchConversations(query: String): Flow<List<ConversationEntity>> =
        db.conversationDao().searchConversations(query)

    suspend fun createConversation(
        title: String = "New LT AI Chat",
        folder: String = "General",
        modelId: String? = null
    ): ConversationEntity {
        val prefs = preferences.stateFlow.first()
        val conv = ConversationEntity(
            id = UUID.randomUUID().toString(),
            title = title,
            folderName = folder,
            modelId = modelId ?: prefs.activeModelId,
            languageMode = prefs.preferredLanguage
        )
        db.conversationDao().upsert(conv)
        return conv
    }

    suspend fun renameConversation(id: String, newTitle: String) {
        db.conversationDao().getById(id)?.let {
            db.conversationDao().upsert(it.copy(title = newTitle.ifBlank { it.title }, updatedAt = System.currentTimeMillis()))
        }
    }

    suspend fun togglePinConversation(id: String) {
        db.conversationDao().getById(id)?.let {
            db.conversationDao().upsert(it.copy(isPinned = !it.isPinned))
        }
    }

    suspend fun toggleArchiveConversation(id: String) {
        db.conversationDao().getById(id)?.let {
            db.conversationDao().upsert(it.copy(isArchived = !it.isArchived))
        }
    }

    suspend fun updateConversationFolder(id: String, folder: String) {
        db.conversationDao().getById(id)?.let {
            db.conversationDao().upsert(it.copy(folderName = folder))
        }
    }

    suspend fun saveDraft(conversationId: String, draft: String) {
        db.conversationDao().getById(conversationId)?.let {
            db.conversationDao().upsert(it.copy(draftText = draft))
        }
    }

    suspend fun deleteConversation(id: String) {
        db.conversationDao().deleteById(id)
        val prefs = preferences.stateFlow.first()
        buildApiService(prefs.backendUrl)?.let { api ->
            runCatching { api.deleteConversation(prefs.authHeaderOrNull(), id) }
        }
    }

    suspend fun clearAllHistory() {
        db.conversationDao().clearAll()
        db.usageDao().clearAll()
    }

    suspend fun sendMessageAndStream(
        conversationId: String,
        userText: String,
        attachmentSummary: String = "",
        imageBase64: String? = null,
        documentContext: String = "",
        onToken: suspend (assistantMsgId: String, fullText: String) -> Unit,
        onFinished: suspend () -> Unit,
        onError: suspend (String) -> Unit
    ) {
        val prefs = preferences.stateFlow.first()
        val isOnline = networkMonitor.isCurrentlyOnline()
        val conv = db.conversationDao().getById(conversationId) ?: createConversation(title = userText.take(36))
        val activeModel = modelManager.registry.findById(prefs.activeModelId)
            ?: modelManager.registry.supportedModels().first()

        val userMsg = MessageEntity(
            id = UUID.randomUUID().toString(),
            conversationId = conv.id,
            role = "user",
            content = userText,
            attachmentSummary = attachmentSummary,
            isPendingSync = !isOnline && !prefs.isDemoMode
        )
        db.messageDao().upsert(userMsg)

        val autoTitle = if (conv.title == "New LT AI Chat" || conv.title.isBlank()) {
            userText.trim().take(42).ifBlank { "LT AI Conversation" }
        } else conv.title

        db.conversationDao().upsert(
            conv.copy(
                title = autoTitle,
                draftText = "",
                updatedAt = System.currentTimeMillis()
            )
        )

        val priorMessages = db.messageDao().getMessagesPaged(conv.id, 20, 0)
            .filter { it.id != userMsg.id && !it.isError }
            .map { ChatMessageDto(role = it.role, content = it.content) }

        val memoryBlock = if (prefs.memoryEnabled) {
            val enabledMemories = db.memoryDao().getEnabledMemories()
            if (enabledMemories.isNotEmpty()) {
                "\n[User Memory Context]\n" + enabledMemories.joinToString("\n") { "- ${it.content}" }
            } else ""
        } else ""

        val effectivePrompt = buildString {
            if (documentContext.isNotBlank()) {
                append("[Attached Document Context]\n")
                append(documentContext.take(6000))
                append("\n\n")
            }
            if (memoryBlock.isNotBlank()) {
                append(memoryBlock)
                append("\n\n")
            }
            append(userText)
        }

        val assistantId = UUID.randomUUID().toString()
        val placeholder = MessageEntity(
            id = assistantId,
            conversationId = conv.id,
            role = "assistant",
            content = "",
            modelUsed = activeModel.displayName
        )
        db.messageDao().upsert(placeholder)

        val buffer = StringBuilder()
        generationManager.generate(
            model = activeModel.copy(
                temperature = prefs.temperature,
                topP = prefs.topP,
                maxOutputTokens = prefs.maxOutputTokens
            ),
            conversationId = conv.id,
            prompt = effectivePrompt,
            history = priorMessages,
            language = prefs.preferredLanguage,
            imageBase64 = imageBase64,
            isDemoMode = prefs.isDemoMode,
            isOnline = isOnline
        ).collect { event ->
            when (event) {
                is StreamEvent.Token -> {
                    buffer.append(event.text)
                    val currentText = buffer.toString()
                    db.messageDao().upsert(placeholder.copy(content = currentText))
                    onToken(assistantId, currentText)
                }
                is StreamEvent.Done -> {
                    val finalText = event.fullText.ifBlank { buffer.toString() }
                    db.messageDao().upsert(
                        placeholder.copy(
                            content = finalText,
                            sourcesJson = event.sourcesJson,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    db.conversationDao().upsert(
                        conv.copy(
                            title = autoTitle,
                            summary = finalText.take(120),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    db.usageDao().insert(
                        UsageRecordEntity(
                            id = UUID.randomUUID().toString(),
                            modelId = activeModel.id,
                            promptTokens = (effectivePrompt.length / 4).coerceAtLeast(1),
                            completionTokens = (finalText.length / 4).coerceAtLeast(1),
                            toolUsed = "chat"
                        )
                    )
                    generationManager.streamingManager.endStream()
                    onFinished()
                }
                is StreamEvent.Error -> {
                    db.messageDao().upsert(
                        placeholder.copy(
                            content = event.message,
                            isError = true
                        )
                    )
                    generationManager.streamingManager.endStream()
                    onError(event.message)
                }
            }
        }
    }

    suspend fun cancelActiveGeneration() {
        val reqId = generationManager.streamingManager.activeRequestId.value ?: return
        val prefs = preferences.stateFlow.first()
        buildApiService(prefs.backendUrl)?.let { api ->
            runCatching { api.cancelChat(prefs.authHeaderOrNull(), CancelRequestDto(reqId)) }
        }
        generationManager.streamingManager.endStream()
    }

    suspend fun deleteMessagesAfter(conversationId: String, timestamp: Long) {
        db.messageDao().deleteAfter(conversationId, timestamp)
    }

    suspend fun updateMessageContent(message: MessageEntity, newContent: String) {
        db.messageDao().upsert(message.copy(content = newContent))
    }

    suspend fun ingestDocument(uri: Uri): Result<DocumentEntity> {
        val extracted = DocumentAndMediaHelper.extractDocument(context, uri)
            .getOrElse { return Result.failure(it) }
        val docId = UUID.randomUUID().toString()
        val prefs = preferences.stateFlow.first()
        val api = buildApiService(prefs.backendUrl)
        var remoteChunks = (extracted.extractedText.length / 800).coerceAtLeast(1)
        var remoteIndexed = false
        var status = "INDEXED_LOCAL"

        if (api != null && networkMonitor.isCurrentlyOnline()) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            if (bytes != null) {
                val part = MultipartBody.Part.createFormData(
                    "file",
                    extracted.fileName,
                    bytes.toRequestBody(extracted.mimeType.toMediaTypeOrNull())
                )
                runCatching {
                    val resp = api.uploadDocument(prefs.authHeaderOrNull(), part)
                    if (resp.isSuccessful && resp.body() != null) {
                        remoteChunks = resp.body()!!.chunk_count
                        remoteIndexed = true
                        status = "INDEXED_QDRANT"
                    }
                }
            }
        }

        val entity = DocumentEntity(
            id = docId,
            fileName = extracted.fileName,
            mimeType = extracted.mimeType,
            sizeBytes = extracted.sizeBytes,
            pageCount = extracted.pageCount,
            extractedPreview = extracted.extractedText,
            chunkCount = remoteChunks,
            isIndexedRemote = remoteIndexed,
            status = status
        )
        db.documentDao().upsert(entity)
        NotificationHelper.notifyTaskCompleted(
            context,
            "Document Processed",
            "${extracted.fileName} ready ($remoteChunks chunks)"
        )
        return Result.success(entity)
    }

    suspend fun deleteDocument(doc: DocumentEntity) {
        db.documentDao().deleteById(doc.id)
        val prefs = preferences.stateFlow.first()
        buildApiService(prefs.backendUrl)?.let { api ->
            runCatching { api.deleteDocument(prefs.authHeaderOrNull(), doc.id) }
        }
    }

    suspend fun addMemory(category: String, content: String) {
        if (content.isBlank()) return
        db.memoryDao().upsert(
            MemoryEntity(
                id = UUID.randomUUID().toString(),
                category = category,
                content = content.trim()
            )
        )
    }

    suspend fun toggleMemory(memory: MemoryEntity) {
        db.memoryDao().upsert(memory.copy(isEnabled = !memory.isEnabled, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteMemory(id: String) {
        db.memoryDao().deleteById(id)
    }

    suspend fun searchWeb(query: String): Result<Pair<Boolean, List<SearchResultItem>>> {
        val prefs = preferences.stateFlow.first()
        val api = buildApiService(prefs.backendUrl)
            ?: return Result.success(false to emptyList())
        if (!networkMonitor.isCurrentlyOnline()) {
            return Result.failure(IllegalStateException("Offline: Web search requires internet connectivity."))
        }
        return runCatching {
            val resp = api.webSearch(prefs.authHeaderOrNull(), query)
            if (!resp.isSuccessful || resp.body() == null) {
                error("Search failed with HTTP ${resp.code()}")
            }
            val body = resp.body()!!
            val items = body.results.map {
                SearchResultItem(
                    title = it.title,
                    url = it.url,
                    publishedDate = it.published_date,
                    snippet = it.summary,
                    sourceName = it.source_name
                )
            }
            body.configured to items
        }
    }

    suspend fun login(email: String, password: String): Result<Unit> {
        val prefs = preferences.stateFlow.first()
        val api = buildApiService(prefs.backendUrl)
            ?: return Result.failure(IllegalStateException("Backend URL not configured. Set server URL in Settings or use Local Demo Mode."))
        return runCatching {
            val resp = api.login(AuthRequestDto(email = email, password = password))
            if (!resp.isSuccessful || resp.body() == null) {
                error("Login failed (${resp.code()})")
            }
            val auth = resp.body()!!
            preferences.setAuthSession(auth.access_token, auth.display_name, auth.email)
        }
    }

    suspend fun register(name: String, email: String, password: String): Result<Unit> {
        val prefs = preferences.stateFlow.first()
        val api = buildApiService(prefs.backendUrl)
            ?: return Result.failure(IllegalStateException("Backend URL not configured. Set server URL in Settings or use Local Demo Mode."))
        return runCatching {
            val resp = api.register(AuthRequestDto(email = email, password = password, display_name = name))
            if (!resp.isSuccessful || resp.body() == null) {
                error("Registration failed (${resp.code()})")
            }
            val auth = resp.body()!!
            preferences.setAuthSession(auth.access_token, auth.display_name, auth.email)
        }
    }

    suspend fun logout() {
        val prefs = preferences.stateFlow.first()
        if (prefs.authToken.isNotBlank()) {
            buildApiService(prefs.backendUrl)?.let { api ->
                runCatching { api.logout("Bearer ${prefs.authToken}") }
            }
        }
        preferences.clearAuthSession()
    }

    suspend fun exportAllDataText(): String {
        val conversations = db.conversationDao().observeAllConversations().first()
        val memories = db.memoryDao().observeMemories().first()
        val sb = StringBuilder()
        sb.appendLine("# LT AI Data Export")
        sb.appendLine("Conversations: ${conversations.size}")
        conversations.forEach { conv ->
            sb.appendLine("\n## ${conv.title} [${conv.folderName}]")
            val msgs = db.messageDao().getMessagesPaged(conv.id, 200, 0)
            msgs.forEach { m ->
                sb.appendLine("${m.role.uppercase()}: ${m.content}")
            }
        }
        sb.appendLine("\n## Saved Memories (${memories.size})")
        memories.forEach { sb.appendLine("- [${it.category}] ${it.content}") }
        return sb.toString()
    }

    suspend fun syncPendingQueue(): Int {
        val pending = db.messageDao().getPendingSyncMessages()
        if (pending.isEmpty() || !networkMonitor.isCurrentlyOnline()) return 0
        pending.forEach { msg ->
            db.messageDao().upsert(msg.copy(isPendingSync = false))
        }
        return pending.size
    }

    fun selectModelIfAvailable(model: ModelConfig, prefs: AppPreferencesState): Boolean {
        return modelManager.isModelConfirmedAvailable(model.id, prefs.isDemoMode)
    }

    private fun AppPreferencesState.authHeaderOrNull(): String? =
        authToken.takeIf { it.isNotBlank() }?.let { "Bearer $it" }
}
