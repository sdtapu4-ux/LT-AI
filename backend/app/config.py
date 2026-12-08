import os
from functools import lru_cache
from pydantic_settings import BaseSettings


class Settings(BaseSettings):
    app_name: str = "LT AI Backend"
    app_version: str = "1.0.0"
    database_url: str = os.getenv("DATABASE_URL", "sqlite:///./lt_ai.db")
    redis_url: str = os.getenv("REDIS_URL", "")
    qdrant_url: str = os.getenv("QDRANT_URL", "")
    qdrant_api_key: str = os.getenv("QDRANT_API_KEY", "")
    jwt_secret: str = os.getenv("JWT_SECRET", "CHANGE_ME_DEV_ONLY_SECRET")
    jwt_algorithm: str = "HS256"
    jwt_expire_minutes: int = 1440
    inference_base_url: str = os.getenv("INFERENCE_BASE_URL", "http://localhost:8001/v1")
    inference_api_key: str = os.getenv("INFERENCE_API_KEY", "")
    default_model_id: str = os.getenv("DEFAULT_MODEL_ID", "lt-ai-qwen2.5-7b")
    search_api_url: str = os.getenv("SEARCH_API_URL", "")
    search_api_key: str = os.getenv("SEARCH_API_KEY", "")
    admin_bootstrap_email: str = os.getenv("ADMIN_EMAIL", "")
    max_upload_mb: int = 20


@lru_cache()
def get_settings() -> Settings:
    return Settings()
