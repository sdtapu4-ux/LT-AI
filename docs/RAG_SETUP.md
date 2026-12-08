# RAG Knowledge Engine Setup

1. Start Qdrant via Docker (`docker compose -f deployment/docker/docker-compose.yml up -d qdrant`).
2. Set `QDRANT_URL=http://localhost:6333` in `.env`.
3. Upload PDF, TXT, MD, or DOCX documents from the Android **PDF & Document RAG** screen or `POST /api/v1/documents/upload`.
4. All vectors are filtered strictly by `user_id` for per-user isolation.
