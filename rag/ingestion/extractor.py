"""RAG Ingestion & Chunking module supporting PDF, TXT, Markdown, and DOCX."""
from typing import List
import io
from pypdf import PdfReader
from docx import Document as DocxDocument


def extract_document_text(filename: str, data: bytes) -> str:
    lower = filename.lower()
    if lower.endswith(".pdf"):
        reader = PdfReader(io.BytesIO(data))
        return "\n".join((p.extract_text() or "") for p in reader.pages).strip()
    if lower.endswith(".docx"):
        doc = DocxDocument(io.BytesIO(data))
        return "\n".join(p.text for p in doc.paragraphs).strip()
    return data.decode("utf-8", errors="ignore").strip()


def split_chunks(text: str, size: int = 800, overlap: int = 120) -> List[str]:
    normalized = " ".join(text.split())
    if not normalized:
        return []
    out, i = [], 0
    while i < len(normalized):
        end = min(len(normalized), i + size)
        out.append(normalized[i:end])
        if end == len(normalized):
            break
        i = max(0, end - overlap)
    return out
