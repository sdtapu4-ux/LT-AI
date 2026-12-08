# Open-Weight Model Setup

LT AI uses licensed open-weight base models served via vLLM or llama.cpp (never falsely claiming pretraining from scratch):
- **Primary Text/Bengali+English:** `Qwen/Qwen2.5-7B-Instruct` (Apache-2.0) + LT AI LoRA adapter
- **Multimodal Vision:** `Qwen/Qwen2.5-VL-7B-Instruct` (Apache-2.0)
- **Alternative:** `google/gemma-2-9b-it` (Gemma Terms of Use)
- **Optional On-Device:** `meta-llama/Llama-3.2-3B-Instruct` Q4_K_M GGUF (external user import; requires >= 6 GB RAM)

Launch vLLM server on GPU:
```bash
vllm serve Qwen/Qwen2.5-7B-Instruct --port 8001 --enable-lora --lora-modules lt-ai-bilingual-lora-v1=./training/checkpoints/lt-ai-qwen2.5-7b-lora-v1
```
