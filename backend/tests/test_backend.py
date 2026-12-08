import sys
from pathlib import Path
from fastapi.testclient import TestClient

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from app.main import app  # noqa: E402
from app.services.rag_service import vector_store  # noqa: E402

client = TestClient(app)


def test_health_and_models_status():
    r = client.get("/api/v1/health")
    assert r.status_code == 200
    assert r.json()["status"] == "ok"

    m = client.get("/api/v1/models/status")
    assert m.status_code == 200
    assert len(m.json()["models"]) >= 3


def test_auth_and_user_isolation():
    r1 = client.post("/api/v1/auth/register", json={"email": "u1@ltai.dev", "password": "password123", "display_name": "U1"})
    r2 = client.post("/api/v1/auth/register", json={"email": "u2@ltai.dev", "password": "password456", "display_name": "U2"})
    t1 = r1.json()["access_token"]
    t2 = r2.json()["access_token"]

    up = client.post(
        "/api/v1/documents/upload",
        headers={"Authorization": f"Bearer {t1}"},
        files={"file": ("notes.txt", b"Quantum tunneling occurs across thin potential barriers.", "text/plain")},
    )
    assert up.status_code == 200

    # User 2 must not see User 1's documents
    docs_u2 = client.get("/api/v1/documents", headers={"Authorization": f"Bearer {t2}"})
    assert docs_u2.status_code == 200
    assert docs_u2.json() == []

    # Admin route blocked for normal user
    adm = client.get("/api/v1/admin/stats", headers={"Authorization": f"Bearer {t1}"})
    assert adm.status_code == 403


def test_rag_user_isolation_and_unavailable_model():
    vector_store.index_document("user_a", "doc_a", "a.txt", "LT AI supports Bengali and English RAG.")
    hits_a = vector_store.retrieve("user_a", "Bengali RAG")
    hits_b = vector_store.retrieve("user_b", "Bengali RAG")
    assert len(hits_a) >= 1
    assert hits_b == []

    chat_resp = client.post(
        "/api/v1/chat",
        json={
            "conversation_id": "conv_1",
            "model_id": "lt-ai-qwen2.5-7b",
            "message": "Hello",
            "request_id": "req_1",
        },
    )
    assert chat_resp.status_code == 503
