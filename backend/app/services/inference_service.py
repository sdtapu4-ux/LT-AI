import asyncio
import json
import logging
from typing import AsyncGenerator, Dict, List
import httpx

from app.config import get_settings
from app.models.schemas import RemoteModelSchema

logger = logging.getLogger("lt_ai.inference")

MODEL_CATALOG: List[RemoteModelSchema] = [
    RemoteModelSchema(
        id="lt-ai-qwen2.5-7b",
        display_name="LT AI 1.0 • Qwen2.5-7B + LoRA",
        base_model="Qwen/Qwen2.5-7B-Instruct",
        version="1.0.0-lora",
        format="SAFETENSORS_VLLM",
        size_label="14.2 GB (FP16)",
        context_length=32768,
        max_output_tokens=4096,
        supports_vision=False,
        supports_bengali=True,
        supports_streaming=True,
        status="UNAVAILABLE",
        license_name="Apache-2.0",
    ),
    RemoteModelSchema(
        id="lt-ai-qwen2.5-vl-7b",
        display_name="LT AI Vision • Qwen2.5-VL-7B",
        base_model="Qwen/Qwen2.5-VL-7B-Instruct",
        version="1.0.0-vl",
        format="SAFETENSORS_VLLM",
        size_label="15.8 GB (FP16)",
        context_length=32768,
        max_output_tokens=4096,
        supports_vision=True,
        supports_bengali=True,
        supports_streaming=True,
        status="UNAVAILABLE",
        license_name="Apache-2.0",
    ),
    RemoteModelSchema(
        id="gemma-2-9b-it",
        display_name="Gemma 2 9B Instruct",
        base_model="google/gemma-2-9b-it",
        version="2.0.0",
        format="SAFETENSORS_VLLM",
        size_label="18.4 GB (BF16)",
        context_length=8192,
        max_output_tokens=2048,
        supports_vision=False,
        supports_bengali=True,
        supports_streaming=True,
        status="UNAVAILABLE",
        license_name="Gemma Terms of Use",
    ),
]


class CancellationRegistry:
    def __init__(self):
        self._cancelled: Dict[str, bool] = {}

    def cancel(self, request_id: str):
        self._cancelled[request_id] = True

    def is_cancelled(self, request_id: str) -> bool:
        return self._cancelled.get(request_id, False)

    def clear(self, request_id: str):
        self._cancelled.pop(request_id, None)


cancellation_registry = CancellationRegistry()


async def check_inference_backend_models() -> List[RemoteModelSchema]:
    settings = get_settings()
    loaded_ids = set()
    try:
        async with httpx.AsyncClient(timeout=3.0) as client:
            headers = {"Authorization": f"Bearer {settings.inference_api_key}"} if settings.inference_api_key else {}
            resp = await client.get(f"{settings.inference_base_url.rstrip('/')}/models", headers=headers)
            if resp.status_code == 200:
                data = resp.json()
                for item in data.get("data", []):
                    loaded_ids.add(item.get("id"))
    except Exception as exc:
        logger.debug("Inference engine unreachable: %s", exc)

    results: List[RemoteModelSchema] = []
    for m in MODEL_CATALOG:
        is_up = (m.id in loaded_ids) or (m.base_model in loaded_ids)
        results.append(m.model_copy(update={"status": "AVAILABLE" if is_up else "UNAVAILABLE"}))
    return results


async def stream_open_weight_chat(
    request_id: str,
    model_id: str,
    messages: List[dict],
    temperature: float,
    top_p: float,
    max_tokens: int,
) -> AsyncGenerator[str, None]:
    settings = get_settings()
    model_meta = next((m for m in MODEL_CATALOG if m.id == model_id), None)
    target_model = model_meta.base_model if model_meta else model_id

    payload = {
        "model": target_model,
        "messages": messages,
        "temperature": temperature,
        "top_p": top_p,
        "max_tokens": max_tokens,
        "stream": True,
    }
    headers = {"Content-Type": "application/json"}
    if settings.inference_api_key:
        headers["Authorization"] = f"Bearer {settings.inference_api_key}"

    try:
        async with httpx.AsyncClient(timeout=90.0) as client:
            async with client.stream(
                "POST",
                f"{settings.inference_base_url.rstrip('/')}/chat/completions",
                json=payload,
                headers=headers,
            ) as response:
                if response.status_code != 200:
                    err_body = (await response.aread()).decode("utf-8", errors="ignore")
                    yield json.dumps({"error": f"Inference server HTTP {response.status_code}: {err_body[:200]}"})
                    return

                async for line in response.aiter_lines():
                    if cancellation_registry.is_cancelled(request_id):
                        break
                    if not line.startswith("data:"):
                        continue
                    raw = line[5:].strip()
                    if raw == "[DONE]":
                        break
                    try:
                        chunk = json.loads(raw)
                        delta = chunk["choices"][0]["delta"].get("content", "")
                        if delta:
                            yield json.dumps({"token": delta})
                    except Exception:
                        continue
    except Exception as exc:
        yield json.dumps({
            "error": f"Open-weight inference server unreachable at {settings.inference_base_url}: {exc}"
        })
    finally:
        cancellation_registry.clear(request_id)
