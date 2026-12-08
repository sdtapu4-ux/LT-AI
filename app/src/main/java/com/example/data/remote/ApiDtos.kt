package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthRequestDto(
    val email: String,
    val password: String,
    val display_name: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val access_token: String,
    val token_type: String = "bearer",
    val user_id: String,
    val email: String,
    val display_name: String,
    val role: String = "user"
)

@JsonClass(generateAdapter = true)
data class ChatMessageDto(
    val role: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class ChatRequestDto(
    val conversation_id: String,
    val model_id: String,
    val message: String,
    val history: List<ChatMessageDto> = emptyList(),
    val language: String = "AUTO",
    val temperature: Float = 0.7f,
    val top_p: Float = 0.9f,
    val max_tokens: Int = 2048,
    val use_rag: Boolean = true,
    val use_memory: Boolean = true,
    val image_base64: String? = null,
    val request_id: String
)

@JsonClass(generateAdapter = true)
data class SourceCitationDto(
    val document_id: String? = null,
    val title: String,
    val chunk_index: Int? = null,
    val score: Float? = null,
    val snippet: String = ""
)

@JsonClass(generateAdapter = true)
data class ChatResponseDto(
    val request_id: String,
    val conversation_id: String,
    val model_id: String,
    val content: String,
    val prompt_tokens: Int = 0,
    val completion_tokens: Int = 0,
    val sources: List<SourceCitationDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class CancelRequestDto(
    val request_id: String
)

@JsonClass(generateAdapter = true)
data class RemoteModelDto(
    val id: String,
    val display_name: String,
    val base_model: String,
    val version: String,
    val format: String,
    val size_label: String,
    val context_length: Int,
    val max_output_tokens: Int,
    val supports_vision: Boolean,
    val supports_bengali: Boolean,
    val supports_streaming: Boolean,
    val status: String,
    val license_name: String
)

@JsonClass(generateAdapter = true)
data class ModelsListResponseDto(
    val models: List<RemoteModelDto>,
    val active_model_id: String? = null
)

@JsonClass(generateAdapter = true)
data class HealthResponseDto(
    val status: String,
    val service: String = "lt-ai-backend",
    val version: String = "1.0.0",
    val active_model_loaded: Boolean = false,
    val vector_db_ready: Boolean = false,
    val search_configured: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DocumentUploadResponseDto(
    val document_id: String,
    val file_name: String,
    val chunk_count: Int,
    val status: String
)

@JsonClass(generateAdapter = true)
data class RemoteDocumentDto(
    val document_id: String,
    val file_name: String,
    val mime_type: String,
    val chunk_count: Int,
    val created_at: String
)

@JsonClass(generateAdapter = true)
data class WebSearchResponseDto(
    val configured: Boolean,
    val message: String? = null,
    val results: List<WebSearchResultDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WebSearchResultDto(
    val title: String,
    val url: String,
    val published_date: String? = null,
    val summary: String,
    val source_name: String = "Web"
)

@JsonClass(generateAdapter = true)
data class UsageSummaryDto(
    val total_requests: Int,
    val total_prompt_tokens: Int,
    val total_completion_tokens: Int
)

@JsonClass(generateAdapter = true)
data class UserProfileDto(
    val user_id: String,
    val email: String,
    val display_name: String,
    val role: String
)
