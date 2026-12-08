package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "conversations",
    indices = [Index("updatedAt"), Index("folderName"), Index("isPinned"), Index("isArchived")]
)
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val folderName: String = "General",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val summary: String = "",
    val modelId: String = "lt-ai-qwen2.5-7b",
    val languageMode: String = "AUTO",
    val draftText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = false
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("conversationId"), Index("createdAt")]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val role: String, // "user" | "assistant" | "system"
    val content: String,
    val modelUsed: String = "",
    val attachmentSummary: String = "",
    val sourcesJson: String = "",
    val isError: Boolean = false,
    val isPendingSync: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "documents",
    indices = [Index("createdAt")]
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val pageCount: Int = 1,
    val extractedPreview: String,
    val chunkCount: Int = 0,
    val isIndexedRemote: Boolean = false,
    val status: String = "INDEXED_LOCAL",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "memories",
    indices = [Index("updatedAt")]
)
data class MemoryEntity(
    @PrimaryKey val id: String,
    val category: String, // "PREFERENCE" | "SUMMARY" | "STUDY_GOAL"
    val content: String,
    val isEnabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "models")
data class ModelEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val baseModel: String,
    val version: String,
    val format: String,
    val sizeLabel: String,
    val contextLength: Int,
    val maxOutputTokens: Int,
    val supportsVision: Boolean,
    val supportsBengali: Boolean,
    val supportsStreaming: Boolean,
    val isLocalCapable: Boolean,
    val status: String, // "AVAILABLE" | "UNAVAILABLE" | "LOCAL_NOT_INSTALLED"
    val licenseName: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "usage_records")
data class UsageRecordEntity(
    @PrimaryKey val id: String,
    val modelId: String,
    val promptTokens: Int,
    val completionTokens: Int,
    val toolUsed: String,
    val createdAt: Long = System.currentTimeMillis()
)
