package com.example.domain.model

enum class ModelFormat {
    SAFETENSORS_VLLM,
    GGUF_Q4_K_M,
    LORA_ADAPTER
}

enum class ModelAvailabilityStatus {
    AVAILABLE,
    UNAVAILABLE,
    LOADING,
    LOCAL_NOT_INSTALLED
}

data class ModelCapabilities(
    val supportsStreaming: Boolean,
    val supportsVision: Boolean,
    val supportsBengali: Boolean,
    val supportsCoding: Boolean,
    val supportsRag: Boolean,
    val supportsLocalGpu: Boolean
)

data class ModelConfig(
    val id: String,
    val displayName: String,
    val baseModel: String,
    val adapterName: String?,
    val version: String,
    val format: ModelFormat,
    val sizeLabel: String,
    val contextLength: Int,
    val maxOutputTokens: Int,
    val licenseName: String,
    val capabilities: ModelCapabilities,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val isLocalOption: Boolean = false
)

data class ModelHealthState(
    val modelId: String,
    val status: ModelAvailabilityStatus,
    val latencyMs: Long? = null,
    val backendReachable: Boolean = false,
    val detail: String = "Not checked",
    val lastCheckedAt: Long = System.currentTimeMillis()
)

data class AttachmentItem(
    val id: String,
    val uriString: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val isImage: Boolean,
    val extractedText: String = "",
    val base64Image: String = "",
    val uploadProgress: Float = 1f
)

data class SearchResultItem(
    val title: String,
    val url: String,
    val publishedDate: String?,
    val snippet: String,
    val sourceName: String
)

enum class StudySubject(val titleEn: String, val titleBn: String, val iconKey: String) {
    MATHEMATICS("Mathematics", "গণিত", "math"),
    PHYSICS("Physics", "পদার্থবিজ্ঞান", "physics"),
    CHEMISTRY("Chemistry", "রসায়ন", "chemistry"),
    BIOLOGY("Biology", "জীববিজ্ঞান", "biology"),
    ENGLISH("English", "ইংরেজি", "english"),
    BENGALI("Bengali", "বাংলা", "bengali"),
    ICT("ICT", "তথ্য ও যোগাযোগ প্রযুক্তি", "ict"),
    PROGRAMMING("Programming", "প্রোগ্রামিং", "code"),
    GENERAL_KNOWLEDGE("General Knowledge", "সাধারণ জ্ঞান", "globe")
}

enum class WritingTemplate(val title: String, val subtitle: String, val systemHint: String) {
    PARAGRAPH("Paragraph Writer", "Structured single or multi-paragraph composition", "Write a well-structured paragraph"),
    ESSAY("Essay Writer", "Academic and analytical essay with clear thesis", "Write an organized essay with intro, body, and conclusion"),
    STORY("Story Writer", "Creative narrative in Bengali or English", "Write an engaging creative story"),
    APPLICATION("Application Writer", "Formal school, university, or office application", "Write a formal application with proper salutation"),
    LETTER("Letter Writer", "Personal or official correspondence", "Write a clear letter"),
    EMAIL("Email Writer", "Professional email with subject line", "Write a concise professional email with subject"),
    SUMMARY("Summary Generator", "Distill key points accurately", "Summarize the input concisely"),
    GRAMMAR("Grammar Checker", "Correct errors and explain fixes", "Check grammar, correct mistakes, and explain changes"),
    TRANSLATION("Translator", "Natural English ↔ Bengali translation", "Translate accurately between English and Bengali"),
    REWRITER("Text Rewriter", "Adjust tone, clarity, and flow", "Rewrite for clarity and impact"),
    EXPLANATION("Explanation Generator", "Clear beginner-friendly breakdown", "Explain clearly step by step"),
    VOCABULARY("Vocabulary Assistant", "Definitions, synonyms, pronunciation, examples", "Provide meaning, pronunciation guide, synonyms, and usage")
}
