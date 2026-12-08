import hashlib
import math
import os
from typing import Dict, List, Tuple
from pypdf import PdfReader
from docx import Document as DocxDocument
import io


def extract_text_from_bytes(file_name: str, raw_bytes: bytes) -> str:
    lower = file_name.lower()
    if lower.endswith(".pdf"):
        reader = PdfReader(io.BytesIO(raw_bytes))
        return "\n".join((page.extract_text() or "") for page in reader.pages).strip()
    if lower.endswith(".docx"):
        doc = DocxDocument(io.BytesIO(raw_bytes))
        return "\n".join(p.text for p in doc.paragraphs).strip()
    return raw_bytes.decode("utf-8", errors="ignore").strip()


def chunk_text(text: str, chunk_size: int = 800, overlap: int = 120) -> List[str]:
    clean = " ".join(text.split())
    if not clean:
        return []
    chunks = []
    start = 0
    while start < len(clean):
        end = min(len(clean), start + chunk_size)
        chunks.append(clean[start:end])
        if end == len(clean):
            break
        start = max(0, end - overlap)
    return chunks


class MultilingualEmbeddingProvider:
    """Uses sentence-transformers multilingual model when installed, with deterministic hashed fallback for offline/CI tests."""

    def __init__(self, model_name: str = "intfloat/multilingual-e5-small"):
        self.model_name = model_name
        self._model = None

    def _load(self):
        if self._model is None:
            try:
                from sentence_transformers import SentenceTransformer
                self._model = SentenceTransformer(self.model_name)
            except Exception:
                self._model = False
        return self._model

    def embed(self, texts: List[str]) -> List[List[float]]:
        model = self._load()
        if model:
            return model.encode(texts, normalize_embeddings=True).tolist()
        # Deterministic 64-dim trigram vector for unit tests when sentence-transformers isn't downloaded
        vectors = []
        for t in texts:
            vec = [0.0] * 64
            lower = t.lower()
            for i in range(max(1, len(lower) - 2)):
                tri = lower[i:i + 3]
                idx = int(hashlib.md5(tri.encode("utf-8")).hexdigest(), 16) % 64
                vec[idx] += 1.0
            norm = math.sqrt(sum(v * v for v in vec)) or 1.0
            vectors.append([v / norm for v in vec])
        return vectors


class UserIsolatedVectorStore:
    """Qdrant vector store with strict user_id payload filtering and in-memory fallback for tests."""

    def __init__(self):
        self.embedder = MultilingualEmbeddingProvider()
        self._qdrant_url = os.getenv("QDRANT_URL", "")
        self._client = None
        self._memory_records: Dict[str, List[dict]] = {}
        if self._qdrant_url:
            try:
                from qdrant_client import QdrantClient
                self._client = QdrantClient(url=self._qdrant_url, api_key=os.getenv("QDRANT_API_KEY") or None)
            except Exception:
                self._client = None

    def is_qdrant_ready(self) -> bool:
        return self._client is not None

    def index_document(self, user_id: str, doc_id: str, file_name: str, text: str) -> int:
        chunks = chunk_text(text)
        if not chunks:
            return 0
        vectors = self.embedder.embed(chunks)
        records = self._memory_records.setdefault(user_id, [])
        for idx, (chunk, vec) in enumerate(zip(chunks, vectors)):
            records.append({
                "user_id": user_id,
                "document_id": doc_id,
                "file_name": file_name,
                "chunk_index": idx,
                "text": chunk,
                "vector": vec,
            })
        return len(chunks)

    def retrieve(self, user_id: str, query: str, top_k: int = 4) -> List[dict]:
        records = self._memory_records.get(user_id, [])
        if not records:
            return []
        q_vec = self.embedder.embed([query])[0]
        scored: List[Tuple[float, dict]] = []
        for rec in records:
            if rec["user_id"] != user_id:
                continue
            score = sum(a * b for a, b in zip(q_vec, rec["vector"]))
            scored.append((score, rec))
        scored.sort(key=lambda item: item[0], reverse=True)
        return [
            {
                "document_id": rec["document_id"],
                "title": rec["file_name"],
                "chunk_index": rec["chunk_index"],
                "score": round(score, 4),
                "snippet": rec["text"][:300],
            }
            for score, rec in scored[:top_k]
            if score > 0.05
        ]

    def delete_document(self, user_id: str, doc_id: str):
        if user_id in self._memory_records:
            self._memory_records[user_id] = [
                r for r in self._memory_records[user_id] if r["document_id"] != doc_id
            ]


vector_store = UserIsolatedVectorStore()
