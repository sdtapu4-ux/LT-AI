# Backend Setup Guide

1. Copy `.env.example` to `.env` and fill in `JWT_SECRET`, `DATABASE_URL`, `QDRANT_URL`, and `INFERENCE_BASE_URL`.
2. Create a Python 3.11 virtual environment:
   ```bash
   python -m venv .venv && source .venv/bin/activate
   pip install -r backend/requirements.txt
   ```
3. Run FastAPI locally:
   ```bash
   cd backend && uvicorn app.main:app --host 0.0.0.0 --port 8000
   ```
4. Run tests: `pytest backend/tests/test_backend.py -v`
