import json
import logging
import os
from typing import List
from fastapi import Depends, FastAPI, File, HTTPException, Request, UploadFile, status
from fastapi.responses import StreamingResponse
from slowapi import Limiter, _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from slowapi.util import get_remote_address
from sqlalchemy.orm import Session
import httpx

from app.config import get_settings
from app.database.db import Conversation, Document, Message, RevokedToken, UsageRecord, User, get_db, init_db
from app.models.schemas import (
    AuthRequest,
    AuthResponse,
    CancelRequest,
    ChatRequest,
    ChatResponse,
    DocumentUploadResponse,
    HealthResponse,
    ModelsListResponse,
    SourceCitation,
)
from app.security.auth import (
    bearer_scheme,
    create_access_token,
    decode_token,
    get_current_user,
    get_optional_user,
    hash_password,
    require_admin,
    verify_password,
)
from app.services.inference_service import (
    cancellation_registry,
    check_inference_backend_models,
    stream_open_weight_chat,
)
from app.services.rag_service import extract_text_from_bytes, vector_store

logging.basicConfig(level=logging.INFO)
logger = logging.getLogger("lt_ai.api")

limiter = Limiter(key_func=get_remote_address)
app = FastAPI(title="LT AI Backend API", version="1.0.0")
app.state.limiter = limiter
app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)


@app.on_event("startup")
def on_startup():
    init_db()


@app.post("/api/v1/auth/register", response_model=AuthResponse)
@limiter.limit("15/minute")
def register(request: Request, body: AuthRequest, db: Session = Depends(get_db)):
    existing = db.query(User).filter(User.email == body.email.lower().strip()).first()
    if existing:
        raise HTTPException(status_code=400, detail="Email already registered")
    settings = get_settings()
    role = "admin" if (settings.admin_bootstrap_email and body.email.lower().strip() == settings.admin_bootstrap_email.lower()) else "user"
    user = User(
        email=body.email.lower().strip(),
        display_name=(body.display_name or body.email.split("@")[0]).strip(),
        password_hash=hash_password(body.password),
        role=role,
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    token = create_access_token(user)
    return AuthResponse(
        access_token=token,
        user_id=user.id,
        email=user.email,
        display_name=user.display_name,
        role=user.role,
    )


@app.post("/api/v1/auth/login", response_model=AuthResponse)
@limiter.limit("20/minute")
def login(request: Request, body: AuthRequest, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.email == body.email.lower().strip()).first()
    if not user or not verify_password(body.password, user.password_hash):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid email or password")
    token = create_access_token(user)
    return AuthResponse(
        access_token=token,
        user_id=user.id,
        email=user.email,
        display_name=user.display_name,
        role=user.role,
    )


@app.post("/api/v1/auth/logout")
def logout(creds=Depends(bearer_scheme), db: Session = Depends(get_db)):
    if creds:
        payload = decode_token(creds.credentials, db)
        jti = payload.get("jti")
        if jti:
            db.add(RevokedToken(jti=jti))
            db.commit()
    return {"status": "logged_out"}


def _build_messages_and_sources(body: ChatRequest, user_id: str | None) -> tuple[list[dict], List[SourceCitation]]:
    sources: List[SourceCitation] = []
    rag_block = ""
    if body.use_rag and user_id:
        hits = vector_store.retrieve(user_id=user_id, query=body.message, top_k=4)
        if hits:
            sources = [SourceCitation(**h) for h in hits]
            rag_block = "\n\n[Retrieved Knowledge Context - cite only verified titles]\n" + "\n".join(
                f"- ({h['title']} #{h['chunk_index']}): {h['snippet']}" for h in hits
            )

    sys_prompt = (
        "You are LT AI, a bilingual Bengali and English assistant created by LT Tapu Sutradhar. "
        "Respond clearly and accurately. Do not invent citations or claim a model was trained from scratch."
        + rag_block
    )
    msgs = [{"role": "system", "content": sys_prompt}]
    for h in body.history[-16:]:
        msgs.append({"role": h.role, "content": h.content})

    if body.image_base64:
        msgs.append({
            "role": "user",
            "content": [
                {"type": "text", "text": body.message},
                {"type": "image_url", "image_url": {"url": f"data:image/jpeg;base64,{body.image_base64}"}},
            ],
        })
    else:
        msgs.append({"role": "user", "content": body.message})
    return msgs, sources


@app.post("/api/v1/chat", response_model=ChatResponse)
@limiter.limit("30/minute")
async def chat(
    request: Request,
    body: ChatRequest,
    user: User | None = Depends(get_optional_user),
    db: Session = Depends(get_db),
):
    models = await check_inference_backend_models()
    chosen = next((m for m in models if m.id == body.model_id), None)
    if not chosen or chosen.status != "AVAILABLE":
        raise HTTPException(status_code=503, detail=f"Model '{body.model_id}' is unavailable on inference backend.")
    if body.image_base64 and not chosen.supports_vision:
        raise HTTPException(status_code=400, detail=f"Model '{body.model_id}' does not support image understanding.")

    messages, sources = _build_messages_and_sources(body, user.id if user else None)
    collected = []
    async for raw_json in stream_open_weight_chat(
        request_id=body.request_id,
        model_id=body.model_id,
        messages=messages,
        temperature=body.temperature,
        top_p=body.top_p,
        max_tokens=body.max_tokens,
    ):
        obj = json.loads(raw_json)
        if "error" in obj:
            raise HTTPException(status_code=502, detail=obj["error"])
        collected.append(obj.get("token", ""))
    full_reply = "".join(collected)

    if user:
        conv = db.query(Conversation).filter(Conversation.id == body.conversation_id, Conversation.user_id == user.id).first()
        if not conv:
            conv = Conversation(id=body.conversation_id, user_id=user.id, title=body.message[:48], model_id=body.model_id)
            db.add(conv)
        db.add(Message(conversation_id=body.conversation_id, role="user", content=body.message))
        db.add(Message(conversation_id=body.conversation_id, role="assistant", content=full_reply, model_used=body.model_id))
        db.add(UsageRecord(user_id=user.id, model_id=body.model_id, prompt_tokens=len(body.message) // 4, completion_tokens=len(full_reply) // 4))
        db.commit()

    return ChatResponse(
        request_id=body.request_id,
        conversation_id=body.conversation_id,
        model_id=body.model_id,
        content=full_reply,
        sources=sources,
    )


@app.post("/api/v1/chat/stream")
@limiter.limit("30/minute")
async def chat_stream(
    request: Request,
    body: ChatRequest,
    user: User | None = Depends(get_optional_user),
):
    models = await check_inference_backend_models()
    chosen = next((m for m in models if m.id == body.model_id), None)
    if not chosen or chosen.status != "AVAILABLE":
        raise HTTPException(status_code=503, detail=f"Model '{body.model_id}' is unavailable on inference backend.")
    if body.image_base64 and not chosen.supports_vision:
        raise HTTPException(status_code=400, detail=f"Model '{body.model_id}' does not support image understanding.")

    messages, sources = _build_messages_and_sources(body, user.id if user else None)

    async def event_generator():
        async for chunk_json in stream_open_weight_chat(
            request_id=body.request_id,
            model_id=body.model_id,
            messages=messages,
            temperature=body.temperature,
            top_p=body.top_p,
            max_tokens=body.max_tokens,
        ):
            yield f"data: {chunk_json}\n\n"
        if sources:
            yield f"data: {json.dumps({'sources': [s.model_dump() for s in sources]})}\n\n"
        yield "data: [DONE]\n\n"

    return StreamingResponse(event_generator(), media_type="text/event-stream")


@app.post("/api/v1/chat/cancel")
def cancel_chat(body: CancelRequest):
    cancellation_registry.cancel(body.request_id)
    return {"status": "cancelled", "request_id": body.request_id}


@app.get("/api/v1/conversations")
def list_conversations(user: User = Depends(get_current_user), db: Session = Depends(get_db), limit: int = 30, offset: int = 0):
    items = (
        db.query(Conversation)
        .filter(Conversation.user_id == user.id)
        .order_by(Conversation.updated_at.desc())
        .offset(offset)
        .limit(limit)
        .all()
    )
    return [{"id": c.id, "title": c.title, "folder_name": c.folder_name, "model_id": c.model_id} for c in items]


@app.get("/api/v1/conversations/{conv_id}")
def get_conversation(conv_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    conv = db.query(Conversation).filter(Conversation.id == conv_id, Conversation.user_id == user.id).first()
    if not conv:
        raise HTTPException(status_code=404, detail="Conversation not found")
    msgs = db.query(Message).filter(Message.conversation_id == conv.id).order_by(Message.created_at.asc()).all()
    return {
        "id": conv.id,
        "title": conv.title,
        "messages": [{"id": m.id, "role": m.role, "content": m.content} for m in msgs],
    }


@app.delete("/api/v1/conversations/{conv_id}")
def delete_conversation(conv_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    conv = db.query(Conversation).filter(Conversation.id == conv_id, Conversation.user_id == user.id).first()
    if not conv:
        raise HTTPException(status_code=404, detail="Conversation not found")
    db.delete(conv)
    db.commit()
    return {"status": "deleted"}


@app.post("/api/v1/documents/upload", response_model=DocumentUploadResponse)
@limiter.limit("10/minute")
async def upload_document(
    request: Request,
    file: UploadFile = File(...),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    allowed_exts = (".pdf", ".txt", ".md", ".docx")
    fname = os.path.basename(file.filename or "document.txt")
    if not fname.lower().endswith(allowed_exts):
        raise HTTPException(status_code=400, detail="Unsupported document type. Allowed: PDF, TXT, MD, DOCX")
    raw = await file.read()
    settings = get_settings()
    if len(raw) > settings.max_upload_mb * 1024 * 1024:
        raise HTTPException(status_code=413, detail="File exceeds maximum upload limit")

    text = extract_text_from_bytes(fname, raw)
    doc = Document(user_id=user.id, file_name=fname, mime_type=file.content_type or "application/octet-stream")
    db.add(doc)
    db.flush()
    chunks = vector_store.index_document(user_id=user.id, doc_id=doc.id, file_name=fname, text=text)
    doc.chunk_count = chunks
    db.commit()
    return DocumentUploadResponse(
        document_id=doc.id,
        file_name=fname,
        chunk_count=chunks,
        status="INDEXED_QDRANT" if vector_store.is_qdrant_ready() else "INDEXED_MEMORY",
    )


@app.get("/api/v1/documents")
def list_documents(user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    docs = db.query(Document).filter(Document.user_id == user.id).order_by(Document.created_at.desc()).all()
    return [
        {
            "document_id": d.id,
            "file_name": d.file_name,
            "mime_type": d.mime_type,
            "chunk_count": d.chunk_count,
            "created_at": d.created_at.isoformat(),
        }
        for d in docs
    ]


@app.delete("/api/v1/documents/{doc_id}")
def delete_document(doc_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    doc = db.query(Document).filter(Document.id == doc_id, Document.user_id == user.id).first()
    if not doc:
        raise HTTPException(status_code=404, detail="Document not found")
    vector_store.delete_document(user_id=user.id, doc_id=doc.id)
    db.delete(doc)
    db.commit()
    return {"status": "deleted"}


@app.get("/api/v1/models", response_model=ModelsListResponse)
async def get_models():
    models = await check_inference_backend_models()
    active = next((m.id for m in models if m.status == "AVAILABLE"), None)
    return ModelsListResponse(models=models, active_model_id=active)


@app.get("/api/v1/models/status", response_model=ModelsListResponse)
async def get_models_status():
    return await get_models()


@app.get("/api/v1/user/profile")
def get_profile(user: User = Depends(get_current_user)):
    return {"user_id": user.id, "email": user.email, "display_name": user.display_name, "role": user.role}


@app.get("/api/v1/usage")
def get_usage(user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    rows = db.query(UsageRecord).filter(UsageRecord.user_id == user.id).all()
    return {
        "total_requests": len(rows),
        "total_prompt_tokens": sum(r.prompt_tokens for r in rows),
        "total_completion_tokens": sum(r.completion_tokens for r in rows),
    }


@app.get("/api/v1/search")
async def web_search(q: str):
    settings = get_settings()
    if not settings.search_api_url or not settings.search_api_key:
        return {"configured": False, "message": "Web search provider not configured on backend.", "results": []}
    async with httpx.AsyncClient(timeout=10.0) as client:
        resp = await client.get(
            settings.search_api_url,
            params={"q": q},
            headers={"Authorization": f"Bearer {settings.search_api_key}"},
        )
        if resp.status_code != 200:
            raise HTTPException(status_code=502, detail="Search provider error")
        return {"configured": True, "results": resp.json().get("results", [])}


@app.get("/api/v1/health", response_model=HealthResponse)
async def health():
    models = await check_inference_backend_models()
    settings = get_settings()
    return HealthResponse(
        status="ok",
        active_model_loaded=any(m.status == "AVAILABLE" for m in models),
        vector_db_ready=vector_store.is_qdrant_ready(),
        search_configured=bool(settings.search_api_url and settings.search_api_key),
    )


# Protected Admin Management System
@app.get("/api/v1/admin/stats")
async def admin_stats(admin: User = Depends(require_admin), db: Session = Depends(get_db)):
    models = await check_inference_backend_models()
    return {
        "total_users": db.query(User).count(),
        "total_conversations": db.query(Conversation).count(),
        "total_documents": db.query(Document).count(),
        "total_usage_events": db.query(UsageRecord).count(),
        "models": [m.model_dump() for m in models],
    }
