# LT AI — Bilingual Liquid Glass AI Ecosystem

**Developer:** LT Tapu Sutradhar  
**Platform:** Native Android (Kotlin, Jetpack Compose, Material 3) + Python FastAPI + Open-Weight AI + Qdrant RAG + QLoRA Training Pipeline

## Architecture Overview
- `app/`: Native Android APK (MVVM, Clean Architecture, Room, DataStore, Retrofit, OkHttp SSE, Coil, SpeechRecognizer, TextToSpeech, Liquid Glass Animation Engine).
- `backend/`: FastAPI API server with JWT auth, PostgreSQL/SQLAlchemy, Alembic, rate limiting, SSE chat streaming, RAG upload/search, and protected admin stats.
- `ai-engine/`: Open-weight model registry (`Qwen2.5`, `Qwen2.5-VL`, `Gemma 2`, `Llama 3.2`), vLLM adapter, and llama.cpp GGUF runner.
- `rag/`: Document ingestion (PDF/TXT/MD/DOCX), chunking, multilingual embeddings, and user-isolated Qdrant retrieval.
- `training/`: PyTorch + Hugging Face Transformers + PEFT + TRL QLoRA fine-tuning, dataset validation, evaluation, and adapter export.
- `deployment/`: Docker Compose stack and systemd service unit.
- `.github/workflows/`: Automated Android APK build (`LT-AI-debug-apk`) and Python backend/training CI tests.

## Documentation Index
- [Android Setup](docs/ANDROID_SETUP.md)
- [Backend Setup](docs/BACKEND_SETUP.md)
- [Model Setup](docs/MODEL_SETUP.md)
- [Model Training](docs/MODEL_TRAINING.md)
- [RAG Setup](docs/RAG_SETUP.md)
- [GitHub Build](docs/GITHUB_BUILD.md)
- [Deployment](docs/DEPLOYMENT.md)
- [Security](docs/SECURITY.md)
- [Troubleshooting](docs/TROUBLESHOOTING.md)
