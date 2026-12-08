# Troubleshooting

- **App shows Local Demo Mode:** Enter your running FastAPI server URL in Settings -> Network & Backend Server and disable Demo Mode.
- **Model shows Unavailable:** Verify vLLM/llama.cpp is running at `INFERENCE_BASE_URL` and check `/api/v1/models/status`.
- **Vision says unsupported:** Switch to `lt-ai-qwen2.5-vl-7b` in Model Center.
- **Web Search unavailable:** Configure `SEARCH_API_URL` and `SEARCH_API_KEY` in backend `.env`.
