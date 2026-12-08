"""Qdrant Vector Retrieval with mandatory per-user isolation."""
from typing import List
from qdrant_client import QdrantClient
from qdrant_client.models import Distance, FieldCondition, Filter, MatchValue, PointStruct, VectorParams


class QdrantUserRetriever:
    def __init__(self, url: str, api_key: str | None = None, collection: str = "lt_ai_knowledge"):
        self.client = QdrantClient(url=url, api_key=api_key)
        self.collection = collection

    def ensure_collection(self, dim: int = 384):
        if not self.client.collection_exists(self.collection):
            self.client.create_collection(
                collection_name=self.collection,
                vectors_config=VectorParams(size=dim, distance=Distance.COSINE),
            )

    def upsert_chunks(self, user_id: str, doc_id: str, title: str, chunks: List[str], vectors: List[List[float]]):
        points = [
            PointStruct(
                id=abs(hash(f"{user_id}:{doc_id}:{idx}")) % (2**63),
                vector=vec,
                payload={"user_id": user_id, "document_id": doc_id, "title": title, "chunk_index": idx, "text": txt},
            )
            for idx, (txt, vec) in enumerate(zip(chunks, vectors))
        ]
        self.client.upsert(collection_name=self.collection, points=points)

    def search(self, user_id: str, query_vector: List[float], top_k: int = 4) -> List[dict]:
        hits = self.client.search(
            collection_name=self.collection,
            query_vector=query_vector,
            query_filter=Filter(must=[FieldCondition(key="user_id", match=MatchValue(value=user_id))]),
            limit=top_k,
        )
        return [
            {
                "document_id": h.payload["document_id"],
                "title": h.payload["title"],
                "chunk_index": h.payload["chunk_index"],
                "score": h.score,
                "snippet": h.payload["text"][:300],
            }
            for h in hits
        ]
