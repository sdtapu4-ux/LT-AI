from typing import List, Optional
from pydantic import BaseModel, Field


class AuthRequest(BaseModel):
    email: str = Field(..., min_length=4, max_length=255)
    password: str = Field(..., min_length=6, max_length=128)
    display_name: Optional[str] = Field(default=None, max_length=120)


class AuthResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    user_id: str
    email: str
    display_name: str
    role: str


class ChatMessageSchema(BaseModel):
    role: str
    content: str


class ChatRequest(BaseModel):
    conversation_id: str
    model_id: str = "lt-ai-qwen2.5-7b"
    message: str = Field(..., min_length=1, max_length=32000)
    history: List[ChatMessageSchema] = Field(default_factory=list)
    language: str = "AUTO"
    temperature: float = Field(default=0.7, ge=0.0, le=2.0)
    top_p: float = Field(default=0.9, ge=0.05, le=1.0)
    max_tokens: int = Field(default=2048, ge=16, le=8192)
    use_rag: bool = True
    use_memory: bool = True
    image_base64: Optional[str] = None
    request_id: str


class SourceCitation(BaseModel):
    document_id: Optional[str] = None
    title: str
    chunk_index: Optional[int] = None
    score: Optional[float] = None
    snippet: str = ""


class ChatResponse(BaseModel):
    request_id: str
    conversation_id: str
    model_id: str
    content: str
    prompt_tokens: int = 0
    completion_tokens: int = 0
    sources: List[SourceCitation] = Field(default_factory=list)


class CancelRequest(BaseModel):
    request_id: str


class RemoteModelSchema(BaseModel):
    id: str
    display_name: str
    base_model: str
    version: str
    format: str
    size_label: str
    context_length: int
    max_output_tokens: int
    supports_vision: bool
    supports_bengali: bool
    supports_streaming: bool
    status: str
    license_name: str


class ModelsListResponse(BaseModel):
    models: List[RemoteModelSchema]
    active_model_id: Optional[str] = None


class HealthResponse(BaseModel):
    status: str
    service: str = "lt-ai-backend"
    version: str = "1.0.0"
    active_model_loaded: bool = False
    vector_db_ready: bool = False
    search_configured: bool = False


class DocumentUploadResponse(BaseModel):
    document_id: str
    file_name: str
    chunk_count: int
    status: str
